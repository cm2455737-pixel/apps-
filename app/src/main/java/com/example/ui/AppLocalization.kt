package com.example.ui

enum class AppLanguage(val code: String, val label: String) {
    ES("ES", "Español"),
    EN("EN", "English")
}

object AppStrings {
    fun t(lang: AppLanguage, es: String, en: String): String =
        if (lang == AppLanguage.ES) es else en

    fun serviceTagline(lang: AppLanguage, name: String): String = when (name) {
        "Corte clásico" -> t(lang, "Estilo limpio", "Clean classic style")
        "Corte + barba" -> t(lang, "Servicio completo", "Full cut & beard")
        "Arreglo de barba" -> t(lang, "Perfilado y detalle", "Shape & razor finish")
        "Corte infantil" -> t(lang, "Para los pequeños", "Kids haircut")
        else -> ""
    }

    fun serviceDisplayName(lang: AppLanguage, name: String): String = if (lang == AppLanguage.ES) {
        name
    } else when (name) {
        "Corte clásico" -> "Classic Haircut"
        "Corte + barba" -> "Haircut + Beard"
        "Arreglo de barba" -> "Beard Trim"
        "Corte infantil" -> "Kids Haircut"
        else -> name
    }

    fun serviceDescription(lang: AppLanguage, name: String): String = if (lang == AppLanguage.ES) {
        when (name) {
            "Corte clásico" -> "Cortes expertos que mezclan elegancia atemporal con precisión moderna. Sal con un estilo hecho a tu medida."
            "Corte + barba" -> "Tu corte estándar elevado a otro nivel: barba, perfilado y detalle para un acabado impecable."
            "Arreglo de barba" -> "Perfilado preciso de barba, patillas y contornos. El detalle que distingue tu look."
            "Corte infantil" -> "Paciencia y estilo para los más pequeños. Un primer corte para recordar."
            else -> ""
        }
    } else {
        when (name) {
            "Corte clásico" -> "Expert cuts blending timeless elegance with modern precision, tailored to your personal look."
            "Corte + barba" -> "Our signature haircut elevated with full beard shaping, razor detailing, and a sharp finish."
            "Arreglo de barba" -> "Precision beard sculpting, sideburn alignment, and clean contours that define your style."
            "Corte infantil" -> "Patient, friendly care for younger guests—a sharp first haircut to remember."
            else -> ""
        }
    }

    fun barberRole(lang: AppLanguage, name: String): String = if (lang == AppLanguage.ES) {
        when (name) {
            "Catrin" -> "Fundador · Navaja clásica"
            "Marco" -> "Degradados · Fades precisos"
            "Javi" -> "Barba · Perfilado y detalle"
            "Diego" -> "Estilo · Textura y tijera"
            "Rafa" -> "Infantil · Paciencia y estilo"
            "Leo" -> "Maestro · Corte clásico"
            else -> ""
        }
    } else {
        when (name) {
            "Catrin" -> "Founder · Straight Razor"
            "Marco" -> "Fades · Precision Blends"
            "Javi" -> "Beards · Lineup & Detail"
            "Diego" -> "Styling · Texture & Scissor"
            "Rafa" -> "Kids · Patience & Care"
            "Leo" -> "Master · Traditional Cuts"
            else -> ""
        }
    }

    fun barberBio(lang: AppLanguage, name: String): String = if (lang == AppLanguage.ES) {
        when (name) {
            "Catrin" -> "El alma de la casa. Afeitado a navaja y cortes clásicos con más de una década de oficio."
            "Marco" -> "Transiciones limpias y contornos marcados. Si buscas un fade impecable, es tu hombre."
            "Javi" -> "Arquitecto de barbas: perfilado, simetría y acabado a navaja para un look definido."
            "Diego" -> "Textura, movimiento y acabados modernos. Ideal si quieres renovar tu estilo."
            "Rafa" -> "El favorito de los pequeños: trato amable, paciencia y cortes que les encantan."
            "Leo" -> "Décadas de experiencia en el corte tradicional. Precisión de la vieja escuela."
            else -> ""
        }
    } else {
        when (name) {
            "Catrin" -> "The heart of the house. Straight-razor shaves and timeless classic cuts backed by over a decade of craft."
            "Marco" -> "Seamless transitions and razor-sharp edges. Your go-to specialist for clean skin fades."
            "Javi" -> "Beard architect: symmetrical shaping, lineups, and hot-blade detailing for a crisp finish."
            "Diego" -> "Texture, movement, and contemporary scissor work—ideal when refreshing your look."
            "Rafa" -> "A favorite with kids: warm patience and clean cuts that little ones actually enjoy."
            "Leo" -> "Decades of old-school barbering mastery with traditional shear and clipper precision."
            else -> ""
        }
    }
}
