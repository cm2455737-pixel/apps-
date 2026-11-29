import express from "express";
import cors from "cors";
import dotenv from "dotenv";
import path from "path";
import { fileURLToPath } from "url";
import appointmentsRouter from "./routes/appointments.js";

dotenv.config();

const app = express();
const PORT = process.env.PORT || 3000;
const __dirname = path.dirname(fileURLToPath(import.meta.url));

app.use(cors());
app.use(express.json());

app.use("/api", appointmentsRouter);
app.use(express.static(path.resolve(__dirname, "../../frontend")));

app.listen(PORT, () => {
  console.log(`Catrin Men's Barbershop server running on http://localhost:${PORT}`);
});
