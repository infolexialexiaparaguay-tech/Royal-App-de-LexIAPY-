package com.example.data.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class DeadlineDayType(val label: String) {
    HABILES("Días hábiles judiciales"),
    CORRIDOS("Días corridos")
}

data class DeadlineRuleSpec(
    val key: String,
    val title: String,
    val fuero: String,
    val codeRef: String,
    val days: Int,
    val dayType: DeadlineDayType,
    val isFatal: Boolean,
    val notes: String
)

data class OfficialLegalPortal(
    val id: String,
    val title: String,
    val institution: String,
    val category: String,
    val url: String,
    val description: String
)

data class DeadlineCalculationResult(
    val ruleTitle: String,
    val codeRef: String,
    val baseDateEpochMs: Long,
    val dueDateEpochMs: Long,
    val formattedBaseDate: String,
    val formattedDueDate: String,
    val daysRequested: Int,
    val dayType: DeadlineDayType,
    val skippedHolidaysAndWeekends: List<String>,
    val remainingCalendarDays: Int,
    val urgency: String
)

object ParaguayDeadlineCalculator {

    private val paraguayTz: TimeZone = TimeZone.getTimeZone("America/Asuncion")

    val officialPortals: List<OfficialLegalPortal> = listOf(
        OfficialLegalPortal(
            id = "gaceta_oficial",
            title = "Gaceta Oficial — Publicación Oficial PY",
            institution = "Presidencia de la República del Paraguay",
            category = "Legislación",
            url = "https://www.gacetaoficial.gov.py/",
            description = "Órgano oficial de publicación de leyes, decretos y actos normativos vigentes de la República."
        ),
        OfficialLegalPortal(
            id = "bacn",
            title = "BACN — Leyes Paraguayas",
            institution = "Biblioteca y Archivo del Congreso Nacional",
            category = "Legislación",
            url = "https://www.bacn.gov.py/leyes-paraguayas",
            description = "Repositorio oficial de leyes vigentes, Constitución Nacional y códigos de la República del Paraguay."
        ),
        OfficialLegalPortal(
            id = "pj_home",
            title = "Portal del Poder Judicial",
            institution = "Poder Judicial del Paraguay",
            category = "Institucional",
            url = "https://www.pj.gov.py/",
            description = "Portal central de acordadas, circunscripciones judiciales, feriados y comunicados oficiales."
        ),
        OfficialLegalPortal(
            id = "csj_portal",
            title = "CSJ — Portal Ciudadano y Profesional",
            institution = "Corte Suprema de Justicia",
            category = "Gestión",
            url = "https://www.csj.gov.py/portal",
            description = "Acceso unificado a trámites en línea, consultas de causas y sistemas de la Corte Suprema."
        ),
        OfficialLegalPortal(
            id = "csj_gestion",
            title = "CSJ — Gestión Jurisdiccional",
            institution = "Corte Suprema de Justicia",
            category = "Gestión",
            url = "https://www.csj.gov.py/gestion/",
            description = "Seguimiento jurisdiccional, estadísticas judiciales y gestión administrativa."
        ),
        OfficialLegalPortal(
            id = "csj_jurisprudencia",
            title = "CSJ — Jurisprudencia",
            institution = "Corte Suprema de Justicia",
            category = "Jurisprudencia",
            url = "https://www.csj.gov.py/jurisprudencia/",
            description = "Buscador oficial de Acuerdos y Sentencias de las Salas Constitucional, Civil y Penal."
        ),
        OfficialLegalPortal(
            id = "csj_legislacion",
            title = "CSJ — Legislación y Acordadas",
            institution = "Corte Suprema de Justicia",
            category = "Legislación",
            url = "https://www.csj.gov.py/legislacion/",
            description = "Digesto normativo de acordadas reglamentarias, resoluciones y legislación compilada por la CSJ."
        ),
        OfficialLegalPortal(
            id = "csj_login",
            title = "Expediente Judicial Electrónico",
            institution = "Aplicaciones CSJ",
            category = "Trámites",
            url = "https://apps.csj.gov.py/login",
            description = "Acceso autenticado para abogados y auxiliares de justicia al sistema de trámites electrónicos."
        ),
        OfficialLegalPortal(
            id = "csj_ingresos",
            title = "Ingresos Judiciales CSJ",
            institution = "Aplicaciones CSJ",
            category = "Trámites",
            url = "https://apps.csj.gov.py/ingresos-judiciales",
            description = "Liquidación y pago de tasas judiciales, antecedentes y aranceles del Poder Judicial."
        )
    )

    val deadlineRules: List<DeadlineRuleSpec> = listOf(
        DeadlineRuleSpec(
            key = "cpc_reposicion",
            title = "Recurso de Reposición (CPC)",
            fuero = "Civil y Comercial",
            codeRef = "Art. 391 CPC (Ley N° 1337/88)",
            days = 3,
            dayType = DeadlineDayType.HABILES,
            isFatal = true,
            notes = "Se interpone dentro de los 3 días hábiles siguientes a la notificación de la providencia o auto."
        ),
        DeadlineRuleSpec(
            key = "cpc_apelacion_sentencia",
            title = "Apelación de Sentencia o A.I. (CPC)",
            fuero = "Civil y Comercial",
            codeRef = "Art. 396 CPC (Ley N° 1337/88)",
            days = 5,
            dayType = DeadlineDayType.HABILES,
            isFatal = true,
            notes = "Plazo de 5 días hábiles para apelar sentencias definitivas (3 días para autos interlocutorios)."
        ),
        DeadlineRuleSpec(
            key = "cpc_traslado_simple",
            title = "Traslado General / Vistas (CPC)",
            fuero = "Civil y Comercial",
            codeRef = "Art. 146 CPC (Ley N° 1337/88)",
            days = 5,
            dayType = DeadlineDayType.HABILES,
            isFatal = true,
            notes = "Plazo general de 5 días hábiles cuando la ley o el juez no fijen uno distinto."
        ),
        DeadlineRuleSpec(
            key = "cpc_contestacion_ordinaria",
            title = "Contestación de Demanda Ordinaria (CPC)",
            fuero = "Civil y Comercial",
            codeRef = "Arts. 222 y 396 CPC (Ley N° 1337/88)",
            days = 18,
            dayType = DeadlineDayType.HABILES,
            isFatal = true,
            notes = "18 días hábiles desde la notificación del traslado (ampliable por distancia según Art. 149 CPC)."
        ),
        DeadlineRuleSpec(
            key = "cpc_expresion_agravios",
            title = "Expresión de Agravios Ordinario (CPC)",
            fuero = "Civil y Comercial",
            codeRef = "Art. 419 CPC (Ley N° 1337/88)",
            days = 18,
            dayType = DeadlineDayType.HABILES,
            isFatal = true,
            notes = "18 días hábiles en recurso concedido libremente contra Sentencia Definitiva."
        ),
        DeadlineRuleSpec(
            key = "csj_inconstitucionalidad",
            title = "Acción de Inconstitucionalidad",
            fuero = "Constitucional",
            codeRef = "Art. 557 CPC (Ley N° 1337/88)",
            days = 9,
            dayType = DeadlineDayType.HABILES,
            isFatal = true,
            notes = "9 días hábiles desde la notificación de la resolución judicial impugnada ante la Sala Constitucional CSJ."
        ),
        DeadlineRuleSpec(
            key = "cpt_contestacion_laboral",
            title = "Contestación de Demanda Laboral (CPT)",
            fuero = "Laboral",
            codeRef = "Art. 114 CPT (Ley N° 742/61)",
            days = 6,
            dayType = DeadlineDayType.HABILES,
            isFatal = true,
            notes = "6 días hábiles judiciales para contestar demanda y reconvenir en el fuero laboral."
        ),
        DeadlineRuleSpec(
            key = "cpp_apelacion_general",
            title = "Apelación General Penal (CPP)",
            fuero = "Penal",
            codeRef = "Art. 462 CPP (Ley N° 1286/98)",
            days = 5,
            dayType = DeadlineDayType.HABILES,
            isFatal = true,
            notes = "5 días desde la notificación del auto interlocutorio en el proceso penal."
        ),
        DeadlineRuleSpec(
            key = "cpp_apelacion_sentencia",
            title = "Apelación Especial Sentencia Penal (CPP)",
            fuero = "Penal",
            codeRef = "Art. 468 CPP (Ley N° 1286/98)",
            days = 10,
            dayType = DeadlineDayType.HABILES,
            isFatal = true,
            notes = "10 días desde la notificación de la sentencia definitiva fundada."
        ),
        DeadlineRuleSpec(
            key = "cna_apelacion",
            title = "Apelación en Niñez y Adolescencia (CNA)",
            fuero = "Niñez y Adolescencia",
            codeRef = "Art. 179 CNA (Ley N° 1680/01)",
            days = 3,
            dayType = DeadlineDayType.HABILES,
            isFatal = true,
            notes = "Plazo abreviado de 3 días en tutela especial de niñez y adolescencia."
        ),
        DeadlineRuleSpec(
            key = "contencioso_adm",
            title = "Demanda Contencioso-Administrativa",
            fuero = "Contencioso Admin.",
            codeRef = "Art. 4 Ley N° 1462/35",
            days = 18,
            dayType = DeadlineDayType.HABILES,
            isFatal = true,
            notes = "18 días hábiles desde la notificación de la resolución administrativa definitiva que agota la vía."
        )
    )

    // Feriados nacionales fijos del Paraguay (Mes 0-indexed en java.util.Calendar)
    private val fixedHolidays: Map<Pair<Int, Int>, String> = mapOf(
        (Calendar.JANUARY to 1) to "Año Nuevo",
        (Calendar.MARCH to 1) to "Día de los Héroes",
        (Calendar.MAY to 1) to "Día del Trabajo",
        (Calendar.MAY to 14) to "Independencia Nacional (14 de Mayo)",
        (Calendar.MAY to 15) to "Independencia Nacional (15 de Mayo)",
        (Calendar.JUNE to 12) to "Paz del Chaco",
        (Calendar.AUGUST to 15) to "Fundación de Asunción",
        (Calendar.SEPTEMBER to 29) to "Victoria de Boquerón",
        (Calendar.DECEMBER to 8) to "Virgen de Caacupé",
        (Calendar.DECEMBER to 25) to "Navidad"
    )

    private fun easterSunday(year: Int): Calendar {
        val a = year % 19
        val b = year / 100
        val c = year % 100
        val d = b / 4
        val e = b % 4
        val f = (b + 8) / 25
        val g = (b - f + 1) / 3
        val h = (19 * a + b - d - g + 15) % 30
        val i = c / 4
        val k = c % 4
        val l = (32 + 2 * e + 2 * i - h - k) % 7
        val m = (a + 11 * h + 22 * l) / 451
        val month = (h + l - 7 * m + 114) / 31
        val day = ((h + l - 7 * m + 114) % 31) + 1
        return Calendar.getInstance(paraguayTz).apply {
            clear()
            set(year, month - 1, day, 12, 0, 0)
        }
    }

    fun getParaguayHolidayName(cal: Calendar): String? {
        val month = cal.get(Calendar.MONTH)
        val day = cal.get(Calendar.DAY_OF_MONTH)
        fixedHolidays[month to day]?.let { return it }

        val year = cal.get(Calendar.YEAR)
        val easter = easterSunday(year)
        val maundyThursday = (easter.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -3) }
        val goodFriday = (easter.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -2) }
        return when {
            isSameDate(cal, maundyThursday) -> "Jueves Santo"
            isSameDate(cal, goodFriday) -> "Viernes Santo"
            else -> null
        }
    }

    fun isBusinessDay(cal: Calendar): Boolean {
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) return false
        return getParaguayHolidayName(cal) == null
    }

    fun calculateDeadline(
        rule: DeadlineRuleSpec,
        baseDateEpochMs: Long,
        nowEpochMs: Long = System.currentTimeMillis()
    ): DeadlineCalculationResult {
        return calculateCustomDeadline(
            title = rule.title,
            codeRef = rule.codeRef,
            days = rule.days,
            dayType = rule.dayType,
            baseDateEpochMs = baseDateEpochMs,
            nowEpochMs = nowEpochMs
        )
    }

    fun calculateCustomDeadline(
        title: String,
        codeRef: String,
        days: Int,
        dayType: DeadlineDayType,
        baseDateEpochMs: Long,
        nowEpochMs: Long = System.currentTimeMillis()
    ): DeadlineCalculationResult {
        val safeDays = days.coerceIn(1, 3650)
        val cursor = Calendar.getInstance(paraguayTz).apply {
            timeInMillis = baseDateEpochMs
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val normalizedBaseMs = cursor.timeInMillis
        val skipped = mutableListOf<String>()

        if (dayType == DeadlineDayType.CORRIDOS) {
            cursor.add(Calendar.DAY_OF_YEAR, safeDays)
            while (!isBusinessDay(cursor)) {
                val reason = getParaguayHolidayName(cursor) ?: "Fin de semana"
                skipped.add("${formatShortDate(cursor.timeInMillis)} ($reason · prórroga Art. 147 CPC)")
                cursor.add(Calendar.DAY_OF_YEAR, 1)
            }
        } else {
            // Art. 145 CPC: los plazos en días hábiles comienzan al día siguiente hábil
            var counted = 0
            while (counted < safeDays) {
                cursor.add(Calendar.DAY_OF_YEAR, 1)
                val dow = cursor.get(Calendar.DAY_OF_WEEK)
                val holiday = getParaguayHolidayName(cursor)
                if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) {
                    skipped.add("${formatShortDate(cursor.timeInMillis)} (Fin de semana)")
                } else if (holiday != null) {
                    skipped.add("${formatShortDate(cursor.timeInMillis)} ($holiday)")
                } else {
                    counted++
                }
            }
        }

        val dueMs = cursor.timeInMillis
        val diffDays = ((dueMs - normalizeToNoon(nowEpochMs)) / (24L * 60 * 60 * 1000)).toInt()
        val urgency = when {
            diffDays <= 2 -> "CRITICA"
            diffDays <= 5 -> "ALTA"
            diffDays <= 12 -> "MEDIA"
            else -> "BAJA"
        }

        return DeadlineCalculationResult(
            ruleTitle = title,
            codeRef = codeRef,
            baseDateEpochMs = normalizedBaseMs,
            dueDateEpochMs = dueMs,
            formattedBaseDate = formatLongDate(normalizedBaseMs),
            formattedDueDate = formatLongDate(dueMs),
            daysRequested = safeDays,
            dayType = dayType,
            skippedHolidaysAndWeekends = skipped,
            remainingCalendarDays = diffDays,
            urgency = urgency
        )
    }

    /**
     * Calcula en tiempo real los días hábiles judiciales restantes en zona America/Asuncion
     * desde [nowEpochMs] hasta [dueDateMillis] excluyendo fines de semana y feriados nacionales PY.
     * Retorna 0 si vence hoy o valor negativo si ya venció.
     */
    fun remainingBusinessDays(
        dueDateMillis: Long,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Int {
        val nowNoon = normalizeToNoon(nowEpochMs)
        val dueNoon = normalizeToNoon(dueDateMillis)
        if (nowNoon == dueNoon) return 0

        val cursor = Calendar.getInstance(paraguayTz)
        var count = 0
        if (dueNoon > nowNoon) {
            cursor.timeInMillis = nowNoon
            var guard = 0
            while (cursor.timeInMillis < dueNoon && guard < 3650) {
                cursor.add(Calendar.DAY_OF_YEAR, 1)
                if (isBusinessDay(cursor)) count++
                guard++
            }
            return count
        } else {
            cursor.timeInMillis = dueNoon
            var guard = 0
            while (cursor.timeInMillis < nowNoon && guard < 3650) {
                cursor.add(Calendar.DAY_OF_YEAR, 1)
                if (isBusinessDay(cursor)) count++
                guard++
            }
            return -count
        }
    }

    fun isDeadlineUrgent(
        dueDateMillis: Long,
        isCompleted: Boolean,
        nowEpochMs: Long = System.currentTimeMillis()
    ): Boolean = !isCompleted && remainingBusinessDays(dueDateMillis, nowEpochMs) <= 3

    private fun normalizeToNoon(epochMs: Long): Long {
        val cal = Calendar.getInstance(paraguayTz).apply {
            timeInMillis = epochMs
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun isSameDate(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    fun formatLongDate(epochMs: Long): String {
        val sdf = SimpleDateFormat("EEEE dd/MM/yyyy", Locale.forLanguageTag("es-PY")).apply {
            timeZone = paraguayTz
        }
        return sdf.format(Date(epochMs)).replaceFirstChar { it.uppercase() }
    }

    fun formatShortDate(epochMs: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.forLanguageTag("es-PY")).apply {
            timeZone = paraguayTz
        }
        return sdf.format(Date(epochMs))
    }
}
