package com.ioslauncher.app.model

/**
 * Estilo de icono estilo iOS, REDIBUJADO: nunca se extrae ni se copia
 * ningún recurso de Apple. El "squircle" se aproxima con esquinas muy
 * redondeadas (22% del lado) y un degradado propio por app, derivado
 * del hash de su paquete: cada app tiene su color, pero ningún icono
 * es una copia del de iOS.
 *
 * Todo puro Kotlin (sin Android) para probarlo en la JVM.
 */
object IconStyle {

    /** Fracción del lado que se usa como radio de esquina (squircle iOS ~22%). */
    const val CORNER_FRACTION = 0.22f

    /** Paleta propia de degradados (inicio, fin) en ARGB. */
    val PALETTE: List<Pair<Int, Int>> = listOf(
        0xFF5B8DEF.toInt() to 0xFF2F6BE4.toInt(), // azul
        0xFF34C759.toInt() to 0xFF1E9E46.toInt(), // verde
        0xFFFF9F0A.toInt() to 0xFFFF6A00.toInt(), // naranja
        0xFFFF375F.toInt() to 0xFFD81B60.toInt(), // rosa
        0xFFAF52DE.toInt() to 0xFF7D2AE8.toInt(), // morado
        0xFF64D2FF.toInt() to 0xFF0A84FF.toInt(), // celeste
        0xFFFFD60A.toInt() to 0xFFFFB340.toInt(), // amarillo
        0xFF8E8E93.toInt() to 0xFF636366.toInt(), // gris
    )

    /** Degradado estable para un paquete: mismo paquete, mismo color. */
    fun gradientFor(packageName: String): Pair<Int, Int> {
        val idx = (packageName.hashCode() and Int.MAX_VALUE) % PALETTE.size
        return PALETTE[idx]
    }

    /** Letra del icono: primera letra del nombre, en mayúscula. */
    fun initialFor(label: String): String {
        val primera = label.trim().firstOrNull { it.isLetterOrDigit() }
        return primera?.uppercaseChar()?.toString() ?: "•"
    }

    /** Radio de esquina en píxeles para un icono de [sizePx] de lado. */
    fun cornerRadiusPx(sizePx: Float): Float = sizePx * CORNER_FRACTION
}
