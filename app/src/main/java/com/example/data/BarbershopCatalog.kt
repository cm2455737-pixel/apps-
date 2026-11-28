package com.example.data

import androidx.annotation.DrawableRes
import com.example.R

data class BarberService(
    val name: String,
    val priceUsd: Int,
    val durationLabel: String,
    val tagline: String,
    val description: String,
    val imageUrl: String
)

data class BarberProfile(
    val name: String,
    val role: String,
    val specialty: String,
    val experience: String,
    val schedule: String,
    val bio: String,
    val imageUrl: String
)

data class GalleryWork(
    val title: String,
    val subtitle: String,
    val imageUrl: String,
    @DrawableRes val drawableRes: Int? = null
)

data class ClientReview(
    val author: String,
    val dateLabel: String,
    val quote: String,
    val rating: Int = 5
)

data class ShopLocation(
    val id: String,
    val countryEs: String,
    val countryEn: String,
    val cityLabel: String,
    val titleEs: String,
    val titleEn: String,
    val address: String,
    val phone: String,
    val hoursEs: String,
    val hoursEn: String,
    val latitude: Double,
    val longitude: Double,
    val searchQuery: String,
    val mapsUrl: String = "",
    val ratingLabel: String = "",
    val amenitiesEs: String = "",
    val amenitiesEn: String = ""
)

object BarbershopCatalog {
    const val INSTAGRAM_URL = "https://www.instagram.com/catrin_mens_barbershop/"
    const val INSTAGRAM_HANDLE = "@catrin_mens_barbershop"
    const val BARBER_ANY = "Sin preferencia"

    const val REFERRAL_DISCOUNT_USD = 5L
    const val REFERRAL_POINTS_EARNED = 100
    const val BOOKING_LOYALTY_POINTS = 50
    const val POINTS_REDEMPTION_COST = 200

    val flagshipLocations: List<ShopLocation> = listOf(
        ShopLocation(
            id = "mexico",
            countryEs = "México",
            countryEn = "Mexico",
            cityLabel = "Puerto Peñasco, Son.",
            titleEs = "Catrin Men's Barber Shop · Puerto Peñasco",
            titleEn = "Catrin Men's Barber Shop · Puerto Peñasco",
            address = "Av. Coahuila 444, Benito Juárez, 83554 Puerto Peñasco, Son.",
            phone = "+52 638 690 0967",
            hoursEs = "Lun – Sáb · 9:15 a. m. – 8:00 p. m. (apertura 9:00 a. m.)",
            hoursEn = "Mon – Sat · 9:15 AM – 8:00 PM (opens 9:00 AM)",
            latitude = 31.306705,
            longitude = -113.5394319,
            searchQuery = "Av. Coahuila 444, Benito Juárez, 83554 Puerto Peñasco, Son.",
            mapsUrl = "https://maps.app.goo.gl/pQAGbNZB6USnxyFR8",
            ratingLabel = "4.7 ★ (11)",
            amenitiesEs = "Acceso y estacionamiento para silla de ruedas · Estacionamiento y Wi-Fi gratis · Débito y NFC",
            amenitiesEn = "Wheelchair-accessible entrance & parking · Free parking & Wi-Fi · Debit card & NFC"
        )
    )

    val times: List<String> = listOf(
        "09:15", "10:00", "11:00", "12:00", "13:00", "14:00",
        "15:00", "16:00", "17:00", "18:00", "19:00", "20:00"
    )

    val services: List<BarberService> = listOf(
        BarberService(
            name = "Corte clásico",
            priceUsd = 25,
            durationLabel = "45 min",
            tagline = "Estilo limpio",
            description = "Cortes expertos que mezclan elegancia atemporal con precisión moderna. Sal con un estilo hecho a tu medida.",
            imageUrl = "https://images.unsplash.com/photo-1493256338651-d82f7acb2b38?q=80&w=800&auto=format&fit=crop"
        ),
        BarberService(
            name = "Corte + barba",
            priceUsd = 40,
            durationLabel = "60 min",
            tagline = "Servicio completo",
            description = "Tu corte estándar elevado a otro nivel: barba, perfilado y detalle para un acabado impecable.",
            imageUrl = "https://images.unsplash.com/photo-1503951914875-452162b0f3f1?q=80&w=800&auto=format&fit=crop"
        ),
        BarberService(
            name = "Arreglo de barba",
            priceUsd = 20,
            durationLabel = "30 min",
            tagline = "Perfilado y detalle",
            description = "Perfilado preciso de barba, patillas y contornos. El detalle que distingue tu look.",
            imageUrl = "https://images.unsplash.com/photo-1599351431202-1e0f0137899a?q=80&w=800&auto=format&fit=crop"
        ),
        BarberService(
            name = "Corte infantil",
            priceUsd = 20,
            durationLabel = "45 min",
            tagline = "Para los pequeños",
            description = "Paciencia y estilo para los más pequeños. Un primer corte para recordar.",
            imageUrl = "https://images.unsplash.com/photo-1512690459411-b9245aed614b?q=80&w=800&auto=format&fit=crop"
        )
    )

    val barbers: List<BarberProfile> = listOf(
        BarberProfile(
            name = "Catrin",
            role = "Fundador",
            specialty = "Navaja clásica",
            experience = "12 años",
            schedule = "Lun – Sáb",
            bio = "El alma de la casa. Afeitado a navaja y cortes clásicos con más de una década de oficio.",
            imageUrl = "https://images.unsplash.com/photo-1506794778202-cad84cf45f1d?q=80&w=600&auto=format&fit=crop"
        ),
        BarberProfile(
            name = "Marco",
            role = "Degradados",
            specialty = "Fades precisos",
            experience = "8 años",
            schedule = "Lun – Sáb",
            bio = "Transiciones limpias y contornos marcados. Si buscas un fade impecable, es tu hombre.",
            imageUrl = "https://images.unsplash.com/photo-1507003211169-0a1dd7228f2d?q=80&w=600&auto=format&fit=crop"
        ),
        BarberProfile(
            name = "Javi",
            role = "Barba",
            specialty = "Perfilado y detalle",
            experience = "7 años",
            schedule = "Lun – Sáb",
            bio = "Arquitecto de barbas: perfilado, simetría y acabado a navaja para un look definido.",
            imageUrl = "https://images.unsplash.com/photo-1500648767791-00dcc994a43e?q=80&w=600&auto=format&fit=crop"
        ),
        BarberProfile(
            name = "Diego",
            role = "Estilo",
            specialty = "Textura y tijera",
            experience = "6 años",
            schedule = "Lun – Sáb",
            bio = "Textura, movimiento y acabados modernos. Ideal si quieres renovar tu estilo.",
            imageUrl = "https://images.unsplash.com/photo-1521119989659-a83eee488004?q=80&w=600&auto=format&fit=crop"
        ),
        BarberProfile(
            name = "Rafa",
            role = "Infantil",
            specialty = "Cortes infantiles",
            experience = "5 años",
            schedule = "Lun – Sáb",
            bio = "El favorito de los pequeños: trato amable, paciencia y cortes que les encantan.",
            imageUrl = "https://images.unsplash.com/photo-1492562080023-ab3db95bfbce?q=80&w=600&auto=format&fit=crop"
        ),
        BarberProfile(
            name = "Leo",
            role = "Maestro",
            specialty = "Corte clásico",
            experience = "20 años",
            schedule = "Lun – Sáb",
            bio = "Décadas de experiencia en el corte tradicional. Precisión de la vieja escuela.",
            imageUrl = "https://images.unsplash.com/photo-1472099645785-5658abf4ff4e?q=80&w=600&auto=format&fit=crop"
        )
    )

    val barberNames: List<String> = barbers.map { it.name }

    val shopPhotos: List<Int> = listOf(
        R.drawable.catrin_shop_2,
        R.drawable.catrin_shop_3,
        R.drawable.catrin_shop_4,
        R.drawable.catrin_shop_1
    )

    val galleryWorks: List<GalleryWork> = listOf(
        GalleryWork(
            title = "‘La Casa’ — Interior Puerto Peñasco",
            subtitle = "Estaciones equipadas, aire acondicionado, Wi-Fi gratis y pago NFC",
            imageUrl = "",
            drawableRes = R.drawable.catrin_shop_2
        ),
        GalleryWork(
            title = "‘Av. Coahuila 444’ — Benito Juárez",
            subtitle = "Acceso y estacionamiento accesible · 83554 Puerto Peñasco, Son.",
            imageUrl = "",
            drawableRes = R.drawable.catrin_shop_3
        ),
        GalleryWork(
            title = "‘Degradado & Diseño’ — Corte en silla",
            subtitle = "Degradado limpio con diseño y perfilado a navaja",
            imageUrl = "",
            drawableRes = R.drawable.catrin_shop_4
        ),
        GalleryWork(
            title = "‘Fachada Catrín’ — Entrada principal",
            subtitle = "@catrin_mens_barbershop · Lun – Sáb 9:15 a. m. – 8:00 p. m.",
            imageUrl = "",
            drawableRes = R.drawable.catrin_shop_1
        )
    )

    val reviews: List<ClientReview> = listOf(
        ClientReview("Daniel G.", "Nov 2023", "De las mejores barberías de la zona. El corte clásico me quedó impecable."),
        ClientReview("Esteban B.", "Oct 2023", "Lugar confiable para cortarse el pelo. Catrin nunca me falla."),
        ClientReview("Marcos A.", "Abr 2023", "Siempre salgo fresco. ¡Aquí traigo también a mis hijos!"),
        ClientReview("José A.", "Abr 2023", "Buen lugar, me gustó mucho cómo me dejaron el degradado."),
        ClientReview("Jorge L.", "Abr 2023", "Buen servicio. Seguro vuelvo la próxima vez."),
        ClientReview("Paola S.", "Abr 2023", "¡Atendieron de lujo a mi esposo! Degradado medio con textura arriba.")
    )

    fun serviceByName(name: String): BarberService? = services.firstOrNull { it.name == name }
}
