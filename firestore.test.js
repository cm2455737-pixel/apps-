const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_catrin_1";
const BOB_UID = "bob_catrin_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function buildBookingPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    clientName: "Chris Marquez",
    serviceName: "Corte clásico",
    barber: "Catrin",
    anyBarber: false,
    date: "2027-10-11",
    time: "15:00",
    price: 25,
    duration: "45 min",
    status: "pending",
    slotId: "2027-10-11_1500_Catrin",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function buildSlotPayload(uid, bookingId, overrides = {}) {
  return {
    userId: uid,
    bookingId,
    date: "2027-10-11",
    time: "15:00",
    barber: "Catrin",
    createdAt: new Date(Date.now() - 1000),
    ...overrides,
  };
}

test("Unauthenticated user: cannot read or write bookings or slots", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("bookings").get());
  await assertFails(unauthDb.collection("slots").where("date", "==", "2027-10-11").get());
  await assertFails(
    unauthDb.collection("bookings").doc("b_unauth").set(buildBookingPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("slots").doc("2027-10-11_1500_Catrin").set(buildSlotPayload(ALICE_UID, "b_unauth"))
  );
});

test("Authenticated owner: atomic batch booking + slot creation succeeds and prevents double-booking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bookingId = "b_alice_1";
  const slotId = "2027-10-11_1500_Catrin";

  const batch = aliceDb.batch();
  batch.set(
    aliceDb.collection("bookings").doc(bookingId),
    buildBookingPayload(ALICE_UID, { clientPhone: "+52 55 1234 5678", notes: "Degradado medio" })
  );
  batch.set(aliceDb.collection("slots").doc(slotId), buildSlotPayload(ALICE_UID, bookingId));
  await assertSucceeds(batch.commit());

  // Double-booking the same slotId by Bob must fail
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const bobBatch = bobDb.batch();
  bobBatch.set(bobDb.collection("bookings").doc("b_bob_1"), buildBookingPayload(BOB_UID));
  bobBatch.set(bobDb.collection("slots").doc(slotId), buildSlotPayload(BOB_UID, "b_bob_1"));
  await assertFails(bobBatch.commit());
});

test("Orphaned booking without paired slot or invalid fields/timestamps is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Orphaned booking without batch slot creation fails existsAfter
  await assertFails(
    aliceDb.collection("bookings").doc("b_orphan").set(buildBookingPayload(ALICE_UID))
  );

  // @DocumentId `id` field inside body must fail
  const batchId = aliceDb.batch();
  batchId.set(aliceDb.collection("bookings").doc("b_with_id"), buildBookingPayload(ALICE_UID, { id: "b_with_id" }));
  batchId.set(aliceDb.collection("slots").doc("2027-10-11_1600_Catrin"), buildSlotPayload(ALICE_UID, "b_with_id", { time: "16:00" }));
  await assertFails(batchId.commit());

  // Oversized clientName (>70 chars) fails
  const batchLong = aliceDb.batch();
  batchLong.set(
    aliceDb.collection("bookings").doc("b_long"),
    buildBookingPayload(ALICE_UID, { clientName: "A".repeat(71), slotId: "2027-10-11_1700_Catrin", time: "17:00" })
  );
  batchLong.set(
    aliceDb.collection("slots").doc("2027-10-11_1700_Catrin"),
    buildSlotPayload(ALICE_UID, "b_long", { time: "17:00" })
  );
  await assertFails(batchLong.commit());

  // Future timestamp fails <= request.time
  const future = new Date(Date.now() + 60000);
  const batchFuture = aliceDb.batch();
  batchFuture.set(
    aliceDb.collection("bookings").doc("b_future"),
    buildBookingPayload(ALICE_UID, { createdAt: future, updatedAt: future, slotId: "2027-10-11_1800_Catrin", time: "18:00" })
  );
  batchFuture.set(
    aliceDb.collection("slots").doc("2027-10-11_1800_Catrin"),
    buildSlotPayload(ALICE_UID, "b_future", { time: "18:00", createdAt: future })
  );
  await assertFails(batchFuture.commit());
});

test("Owner can cancel booking and release slot; terminal state & immutable fields enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bookingId = "b_cancel_1";
  const slotId = "2027-10-11_1500_Catrin";

  const createBatch = aliceDb.batch();
  createBatch.set(aliceDb.collection("bookings").doc(bookingId), buildBookingPayload(ALICE_UID));
  createBatch.set(aliceDb.collection("slots").doc(slotId), buildSlotPayload(ALICE_UID, bookingId));
  await assertSucceeds(createBatch.commit());

  // Ghost field / immutable field mutation rejected
  await assertFails(
    aliceDb.collection("bookings").doc(bookingId).update({
      status: "cancelled",
      price: 5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Atomic cancellation + slot release succeeds
  const cancelBatch = aliceDb.batch();
  cancelBatch.update(aliceDb.collection("bookings").doc(bookingId), {
    status: "cancelled",
    updatedAt: new Date(Date.now() - 500),
  });
  cancelBatch.delete(aliceDb.collection("slots").doc(slotId));
  await assertSucceeds(cancelBatch.commit());

  // Terminal state: cannot update once cancelled
  await assertFails(
    aliceDb.collection("bookings").doc(bookingId).update({
      status: "pending",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Cross-user isolation & Kotlin query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const bookingId = "b_alice_2";
  const slotId = "2027-10-11_1900_Marco";

  const batch = aliceDb.batch();
  batch.set(
    aliceDb.collection("bookings").doc(bookingId),
    buildBookingPayload(ALICE_UID, { barber: "Marco", time: "19:00", slotId })
  );
  batch.set(
    aliceDb.collection("slots").doc(slotId),
    buildSlotPayload(ALICE_UID, bookingId, { barber: "Marco", time: "19:00" })
  );
  await assertSucceeds(batch.commit());

  // Bob cannot read, update, or delete Alice's booking or release Alice's slot
  await assertFails(bobDb.collection("bookings").doc(bookingId).get());
  await assertFails(bobDb.collection("bookings").doc(bookingId).update({ status: "cancelled", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobDb.collection("bookings").doc(bookingId).delete());
  await assertFails(bobDb.collection("slots").doc(slotId).delete());

  // Filtered Kotlin queries succeed
  await assertSucceeds(aliceDb.collection("bookings").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(bobDb.collection("slots").where("date", "==", "2027-10-11").get());

  // Unfiltered bookings list query fails
  await assertFails(aliceDb.collection("bookings").get());
});
