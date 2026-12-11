package com.example.data.repository

import com.example.data.local.JurisprudenciaEntity
import com.example.data.local.KnowledgeArticleEntity
import com.example.data.local.NormativaEntity
import com.example.data.local.PromptTemplateEntity
import com.example.data.local.TemplateEntity
import com.example.data.local.WorkflowAutomationEntity
import com.example.data.local.WorkspaceEntity
import com.example.data.model.CorpusCollection
import com.example.data.model.IntegrationConnectorStatus
import com.example.data.model.KnowledgeWorkflowStatus
import com.example.data.model.LawArticle
import com.example.data.model.LegalField
import com.example.data.model.PromptVisibility
import com.example.data.model.SourceHierarchyType
import com.example.data.model.SourceVerificationState
import com.example.data.model.WorkflowExecutionStatus

object ParaguayanLawData {

    val paraguayanLaws: List<LawArticle> = listOf(
        LawArticle(
            id = "cn-137",
            codeName = "Constitución Nacional de 1992",
            articleNumber = "Art. 137",
            title = "De la Supremacía de la Constitución",
            field = LegalField.CONSTITUCIONAL,
            content = "La ley suprema de la República es la Constitución. Esta, los tratados, convenios y acuerdos internacionales aprobados y ratificados, las leyes dictadas por el Congreso y otras disposiciones jurídicas de inferior jerarquía, integran el derecho positivo nacional en el orden de prelación enunciado.",
            jurisprudenceQuote = "CSJ Sala Constitucional: El control de constitucionalidad garantiza la prelación normativa de la Carta Magna frente a normas secundarias.",
            source = "BACN - Constitución Nacional del Paraguay (1992)",
            hierarchyType = SourceHierarchyType.PUBLICACION_OFICIAL,
            verificationState = SourceVerificationState.VIGENTE_VERIFICADO
        ),
        LawArticle(
            id = "cn-16",
            codeName = "Constitución Nacional de 1992",
            articleNumber = "Art. 16",
            title = "De la Defensa en Juicio",
            field = LegalField.CONSTITUCIONAL,
            content = "La defensa en juicio de las personas y de sus derechos es inviolable. Toda persona tiene derecho a ser juzgada por tribunales y jueces competentes, independientes e imparciales.",
            jurisprudenceQuote = "CSJ Sala Constitucional: La notificación regular y el respeto al contradictorio integran el núcleo inviolable de la defensa en juicio.",
            source = "BACN - Constitución Nacional del Paraguay (1992)",
            hierarchyType = SourceHierarchyType.PUBLICACION_OFICIAL,
            verificationState = SourceVerificationState.VIGENTE_VERIFICADO
        ),
        LawArticle(
            id = "cn-17",
            codeName = "Constitución Nacional de 1992",
            articleNumber = "Art. 17",
            title = "De los Derechos Procesales",
            field = LegalField.CONSTITUCIONAL,
            content = "En el proceso penal, o en cualquier otro del cual pudiera derivarse pena o sanción, toda persona tiene derecho a: 1) que sea presumida su inocencia; 2) que se le juzgue en juicio público; 3) que no se le condene sin juicio previo fundado en una ley anterior al hecho del proceso; 4) que no se le obligue a declarar contra sí misma.",
            jurisprudenceQuote = "CSJ Sala Penal: La presunción de inocencia y el juicio previo fundado en ley anterior son garantías de aplicación directa.",
            source = "BACN - Constitución Nacional del Paraguay (1992)",
            hierarchyType = SourceHierarchyType.PUBLICACION_OFICIAL,
            verificationState = SourceVerificationState.VIGENTE_VERIFICADO
        ),
        LawArticle(
            id = "cn-135",
            codeName = "Constitución Nacional de 1992",
            articleNumber = "Art. 135",
            title = "Del Hábeas Data",
            field = LegalField.CONSTITUCIONAL,
            content = "Toda persona puede acceder a la información y a los datos que sobre sí misma, o sobre sus bienes, obren en registros oficiales o privados de carácter público, así como conocer el uso que se haga de los mismos y de su finalidad. Podrá solicitar ante el magistrado competente la actualización, la rectificación o la destrucción de aquellos, si fuesen erróneos o afectaran ilegítimamente sus derechos.",
            jurisprudenceQuote = "CSJ Sala Constitucional: El Hábeas Data tutela la autodeterminación informativa y el control sobre datos personales.",
            source = "BACN - Constitución Nacional del Paraguay (1992)",
            hierarchyType = SourceHierarchyType.PUBLICACION_OFICIAL,
            verificationState = SourceVerificationState.VIGENTE_VERIFICADO
        ),
        LawArticle(
            id = "ley-7593-control",
            codeName = "Ley N° 7593/2025 - Punto de Control Normativo de Datos Personales",
            articleNumber = "Control de Vigencia y Reglamentación",
            title = "Marco de Protección Integral de Datos Personales (Requiere Verificación Oficial)",
            field = LegalField.CONSTITUCIONAL,
            content = "Punto de control obligatorio de cumplimiento: antes de invocar obligaciones reglamentarias, plazos de adecuación, autoridad de aplicación o régimen sancionatorio de la Ley N° 7593/2025, verificar su publicación literal, entrada en vigencia y decretos reglamentarios directamente en Gaceta Oficial (gacetaoficial.gov.py) y BACN (bacn.gov.py/leyes-paraguayas).",
            jurisprudenceQuote = "Criterio de trazabilidad documental (§11.2): No atribuir disposiciones reglamentarias sin contrastar el texto oficial vigente.",
            source = "Gaceta Oficial / BACN (Verificación requerida)",
            vigenciaStatus = "NO VERIFICADO · Verificar en Gaceta Oficial",
            officialUrl = "https://www.gacetaoficial.gov.py/",
            hierarchyType = SourceHierarchyType.PUBLICACION_OFICIAL,
            verificationState = SourceVerificationState.NO_VERIFICADO
        ),
        LawArticle(
            id = "ley-6534",
            codeName = "Ley N° 6534/2020 - Protección de Datos Personales Crediticios",
            articleNumber = "Art. 4 y 5",
            title = "Consentimiento, Confidencialidad y Seguridad de Datos Personales",
            field = LegalField.CONSTITUCIONAL,
            content = "El tratamiento de datos personales es lícito cuando el titular presta su consentimiento expreso, libre e informado, o cuando exista obligación legal. Los responsables y encargados de tratamiento deben adoptar medidas técnicas y organizativas que garanticen la confidencialidad, integridad y seguridad de la información.",
            jurisprudenceQuote = "CSJ: La tutela de los datos personales exige trazabilidad de accesos, finalidad legítima y resguardo ante divulgación no autorizada.",
            source = "BACN - Ley N° 6534/2020",
            hierarchyType = SourceHierarchyType.REPOSITORIO_OFICIAL,
            verificationState = SourceVerificationState.VIGENTE_VERIFICADO
        ),
        LawArticle(
            id = "ley-5282",
            codeName = "Ley N° 5282/2014 - Libre Acceso Ciudadano a la Información Pública",
            articleNumber = "Art. 1 y 2",
            title = "Transparencia Gubernamental y Fuente Pública Oficial",
            field = LegalField.CONTENCIOSO_ADMINISTRATIVO,
            content = "Reglamenta el artículo 28 de la Constitución Nacional garantizando a toda persona el derecho de acceder a la información pública que obra en poder de fuentes públicas estatales, distinguiendo documentos públicos oficiales de información reservada por ley.",
            jurisprudenceQuote = "CSJ Sala Constitucional: La información pública estatal se presume accesible salvo excepción legal expresa.",
            source = "BACN - Ley N° 5282/2014",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas",
            hierarchyType = SourceHierarchyType.REPOSITORIO_OFICIAL,
            verificationState = SourceVerificationState.VIGENTE_VERIFICADO
        ),
        LawArticle(
            id = "ley-1328",
            codeName = "Ley N° 1328/1998 - Derecho de Autor y Derechos Conexos",
            articleNumber = "Art. 3 y 12",
            title = "Respeto a Bibliografía Jurídica Licenciada y Obras Doctrinales",
            field = LegalField.CIVIL_COMERCIAL,
            content = "Protege las obras literarias, científicas y doctrinales, exigiendo licencia, autorización o cita lícita para incorporar contenidos doctrinales en colecciones internas o sistemas de conocimiento jurídico.",
            jurisprudenceQuote = "Criterio de cumplimiento (§11.2): Colección C (doctrina) solo incorpora obras con licencia o cita autorizada.",
            source = "BACN - Ley N° 1328/1998",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas",
            hierarchyType = SourceHierarchyType.REPOSITORIO_OFICIAL,
            verificationState = SourceVerificationState.VIGENTE_VERIFICADO
        ),
        LawArticle(
            id = "ley-4017",
            codeName = "Ley N° 4017/2010 y Ley N° 6822/2021 - Servicios de Confianza y Firma Electrónica",
            articleNumber = "Art. 2 y 7 (ref. Ley 6822/21)",
            title = "Equivalencia Funcional del Documento y Firma Electrónica Cualificada",
            field = LegalField.CIVIL_COMERCIAL,
            content = "Se reconoce la validez jurídica de la firma electrónica, la firma digital cualificada, los mensajes de datos y el expediente electrónico. La firma electrónica cualificada emitida por un prestador habilitado goza de equivalente fuerza probatoria a la firma manuscrita (régimen actualizado por la Ley N° 6822/2021).",
            jurisprudenceQuote = "CSJ: Los documentos electrónicos suscritos mediante firma cualificada satisfacen el requisito legal de forma escrita.",
            source = "BACN - Ley N° 6822/2021 (sustituye Ley N° 4017/2010)",
            vigenciaStatus = "MODIFICADA · Ley 6822/21",
            officialUrl = "https://www.bacn.gov.py/leyes-paraguayas",
            hierarchyType = SourceHierarchyType.TEXTO_CONSOLIDADO,
            verificationState = SourceVerificationState.MODIFICADO
        ),
        LawArticle(
            id = "cpc-145",
            codeName = "Código Procesal Civil - Ley 1337/88",
            articleNumber = "Art. 145",
            title = "Cómputo de los Plazos Procesales",
            field = LegalField.CIVIL_COMERCIAL,
            content = "Los plazos procesales empezarán a correr al día siguiente de la notificación respectiva. En los plazos fijados en días se computarán únicamente los días hábiles judiciales. Son inhábiles los sábados, domingos, feriados oficiales y aquellos declarados por la Corte Suprema de Justicia.",
            jurisprudenceQuote = "CSJ Sala Civil: El cómputo de plazos en días hábiles excluye feriados nacionales, feria judicial y asuetos dispuestos por Acordada de la CSJ.",
            source = "BACN - Ley N° 1337/88 Código Procesal Civil"
        ),
        LawArticle(
            id = "cpc-215",
            codeName = "Código Procesal Civil - Ley 1337/88",
            articleNumber = "Art. 215",
            title = "Forma y Requisitos de la Demanda",
            field = LegalField.CIVIL_COMERCIAL,
            content = "La demanda será deducida por escrito y contendrá: a) el nombre y domicilio real del demandante; b) el nombre y domicilio real del demandado; c) la designación precisa de lo que se demanda; d) los hechos en que se funde, explicados claramente; e) el derecho expuesto sucintamente; y f) la petición en términos claros y positivos.",
            jurisprudenceQuote = "CSJ Sala Civil: La claridad en la exposición de los hechos y la determinación precisa del objeto aseguran el derecho de defensa del demandado.",
            source = "BACN - Ley N° 1337/88 Código Procesal Civil"
        ),
        LawArticle(
            id = "cpc-396",
            codeName = "Código Procesal Civil - Ley 1337/88",
            articleNumber = "Art. 396",
            title = "Traslado de la Demanda y Plazo de Contestación",
            field = LegalField.CIVIL_COMERCIAL,
            content = "Presentada la demanda en la forma prescripta por el Art. 215, el juez dará traslado de ella al demandado para que la conteste dentro del plazo de diez y ocho (18) días en el proceso de conocimiento ordinario, bajo apercibimiento de tener por ciertos los hechos pertinentes expuestos en ella.",
            jurisprudenceQuote = "CSJ Sala Civil y Comercial: El plazo de 18 días hábiles para contestar la demanda ordinaria es perentorio e improrrogable.",
            source = "BACN - Ley N° 1337/88 Código Procesal Civil"
        ),
        LawArticle(
            id = "cpc-403",
            codeName = "Código Procesal Civil - Ley 1337/88",
            articleNumber = "Art. 403",
            title = "Excepciones Previas Admisibles",
            field = LegalField.CIVIL_COMERCIAL,
            content = "Las únicas excepciones admisibles en forma de previo y especial pronunciamiento son: incompetencia de jurisdicción, falta de personería en el demandante o demandado, litispendencia, defecto legal en la forma de proponer la demanda, cosa juzgada, transacción, prescripción y falta de acción manifiesta.",
            jurisprudenceQuote = "CSJ Sala Civil: Las excepciones previas están taxativamente enumeradas y deben oponerse dentro del plazo para contestar la demanda.",
            source = "BACN - Ley N° 1337/88 Código Procesal Civil"
        ),
        LawArticle(
            id = "cpc-172",
            codeName = "Código Procesal Civil - Ley 1337/88",
            articleNumber = "Art. 172",
            title = "Caducidad o Perención de Instancia",
            field = LegalField.CIVIL_COMERCIAL,
            content = "Se producirá la caducidad de la instancia cuando no se instare el curso del proceso dentro del plazo de seis (6) meses en primera o única instancia, y de tres (3) meses en segunda o ulterior instancia. El plazo se computará desde la última notificación o actuación judicial que tuviere por objeto impulsar el procedimiento.",
            jurisprudenceQuote = "CSJ Sala Civil: El impulso procesal compete a las partes; la inactividad durante seis meses produce la caducidad de instancia.",
            source = "BACN - Ley N° 1337/88 Código Procesal Civil"
        ),
        LawArticle(
            id = "cc-715",
            codeName = "Código Civil Paraguayo - Ley 1183/85",
            articleNumber = "Art. 715",
            title = "Fuerza Obligatoria de los Contratos",
            field = LegalField.CIVIL_COMERCIAL,
            content = "Las convenciones hechas en los contratos forman para las partes una regla a la cual deben someterse como a la ley misma, y deben ser cumplidas de buena fe. Ellas obligan a lo que esté expresado, y a todas las consecuencias virtualmente comprendidas.",
            jurisprudenceQuote = "CSJ Sala Civil: La autonomía de la voluntad encuentra límite en el orden público, la buena fe contractual y la prohibición del abuso del derecho.",
            source = "BACN - Ley N° 1183/85 Código Civil"
        ),
        LawArticle(
            id = "cc-1834",
            codeName = "Código Civil Paraguayo - Ley 1183/85",
            articleNumber = "Art. 1834",
            title = "De la Responsabilidad Civil por Hechos Ilícitos",
            field = LegalField.CIVIL_COMERCIAL,
            content = "El que comete un acto ilícito queda obligado a indemnizar el daño causado. La culpa comprende tanto el dolo como la negligencia o impericia. El daño comprende el valor de la pérdida sufrida y el de la ganancia dejada de obtener (daño emergente y lucro cesante), así como la justa reparación del daño moral.",
            jurisprudenceQuote = "CSJ Sala Civil: La reparación integral exige acreditar el hecho antijurídico, el daño cierto, el nexo causal y el factor de atribución.",
            source = "BACN - Ley N° 1183/85 Código Civil"
        ),
        LawArticle(
            id = "cc-659",
            codeName = "Código Civil Paraguayo - Ley 1183/85",
            articleNumber = "Art. 659",
            title = "Prescripción Liberatoria Ordinaria",
            field = LegalField.CIVIL_COMERCIAL,
            content = "Prescriben por diez (10) años todas las acciones personales que no tengan fijado por la ley un plazo menor. Prescriben a los dos (2) años las acciones de responsabilidad civil extracontractual y las derivadas del contrato de locación.",
            jurisprudenceQuote = "CSJ Sala Civil: La prescripción liberatoria extingue la acción por el transcurso del tiempo y la inacción del acreedor.",
            source = "BACN - Ley N° 1183/85 Código Civil"
        ),
        LawArticle(
            id = "cl-91",
            codeName = "Código del Trabajo - Ley 213/93",
            articleNumber = "Art. 91",
            title = "Indemnización por Despido Injustificado",
            field = LegalField.LABORAL,
            content = "En caso de despido sin causa justificada dispuesto por el empleador, habiendo o no mediado preaviso, este deberá abonar al trabajador una indemnización equivalente a quince (15) días de salario por cada año de servicio o fracción superior a seis meses, calculada sobre el promedio de los salarios devengados durante los últimos seis meses.",
            jurisprudenceQuote = "CSJ Sala Civil y Laboral: La base salarial del Art. 91 incluye las remuneraciones ordinarias y complementarias habituales.",
            source = "BACN - Ley N° 213/93 Código del Trabajo"
        ),
        LawArticle(
            id = "cl-87",
            codeName = "Código del Trabajo - Ley 213/93",
            articleNumber = "Art. 87",
            title = "Del Plazo de Preaviso Legal",
            field = LegalField.LABORAL,
            content = "El preaviso es obligatorio y deberá darse por escrito: a) 30 días hasta un año de servicio; b) 45 días de uno a cinco años; c) 60 días de cinco a diez años; d) 90 días con más de diez años de servicio.",
            jurisprudenceQuote = "Tribunales del Trabajo de Asunción: La falta de preaviso escrito obliga al pago de la indemnización sustitutiva equivalente al período legal.",
            source = "BACN - Ley N° 213/93 Código del Trabajo"
        ),
        LawArticle(
            id = "cl-243",
            codeName = "Código del Trabajo - Ley 213/93",
            articleNumber = "Art. 243",
            title = "Del Aguinaldo o Remuneración Anual Complementaria",
            field = LegalField.LABORAL,
            content = "Queda establecida una remuneración anual complementaria o aguinaldo, equivalente a la doceava (1/12) parte de las remuneraciones devengadas durante el año calendario a favor del trabajador en todo concepto. Es inembargable y debe abonarse antes del 31 de diciembre o al término de la relación laboral.",
            jurisprudenceQuote = "CSJ Sala Laboral: El aguinaldo proporcional integra de pleno derecho la liquidación final al término de la relación laboral.",
            source = "BACN - Ley N° 213/93 Código del Trabajo"
        ),
        LawArticle(
            id = "cna-93",
            codeName = "Código de la Niñez y la Adolescencia - Ley 1680/01",
            articleNumber = "Art. 93",
            title = "Del Deber y Medida Cautelar de Alimentos",
            field = LegalField.NINEZ_ADOLESCENCIA,
            content = "El padre y la madre tienen el deber de alimentar a sus hijos menores de edad. En caso de incumplimiento, el juez de la Niñez y la Adolescencia ordenará de oficio o a petición de parte una pensión alimenticia provisoria, pudiendo decretar retención sobre salarios hasta un máximo del cincuenta por ciento (50%).",
            jurisprudenceQuote = "CSJ: El interés superior del niño prevalece en los procesos alimentarios y habilita medidas provisorias inmediatas.",
            source = "BACN - Ley N° 1680/01 Código de la Niñez y la Adolescencia"
        ),
        LawArticle(
            id = "cp-192",
            codeName = "Código Penal Paraguayo - Ley 1160/97",
            articleNumber = "Art. 192",
            title = "Lesión de Confianza",
            field = LegalField.PENAL,
            content = "El que en base a una ley, a una resolución administrativa o judicial, o a un contrato, hubiera asumido la responsabilidad de proteger el patrimonio de otro, y causara un perjuicio patrimonial a este mediando violación de sus deberes de custodia, será castigado con pena privativa de libertad de hasta cinco años o con multa.",
            jurisprudenceQuote = "CSJ Sala Penal: Requiere posición de garante patrimonial, infracción del deber de lealtad o custodia y perjuicio patrimonial efectivo.",
            source = "BACN - Ley N° 1160/97 Código Penal"
        ),
        LawArticle(
            id = "cpp-136",
            codeName = "Código Procesal Penal - Ley 1286/98",
            articleNumber = "Art. 136",
            title = "Duración Máxima del Procedimiento Penal",
            field = LegalField.PENAL,
            content = "Toda persona tendrá derecho a una resolución en tiempo razonable. El procedimiento ordinario tendrá una duración máxima de tres (3) años, contados desde el primer acto del procedimiento, con las reglas de suspensión y prórroga previstas en la ley vigente.",
            jurisprudenceQuote = "CSJ Sala Penal: El vencimiento del plazo máximo sin sentencia firme habilita el control de extinción de la acción penal conforme la Ley 1286/98 y sus modificatorias.",
            source = "BACN - Ley N° 1286/98 Código Procesal Penal"
        ),
        LawArticle(
            id = "ley-1462",
            codeName = "Ley N° 1462/1935 - Procedimiento en lo Contencioso-Administrativo",
            articleNumber = "Art. 4",
            title = "Plazo de Interposición de Demanda Contencioso-Administrativa",
            field = LegalField.CONTENCIOSO_ADMINISTRATIVO,
            content = "La demanda contencioso-administrativa debe deducirse dentro del plazo perentorio de diez y ocho (18) días hábiles contados desde la notificación de la resolución administrativa definitiva que cause estado, luego de agotada la vía administrativa.",
            jurisprudenceQuote = "Tribunal de Cuentas: El agotamiento previo de la vía administrativa y el cómputo de 18 días hábiles son presupuestos de admisibilidad de la acción.",
            source = "BACN / Poder Judicial - Ley N° 1462/1935"
        )
    )

    val seedNormativas: List<NormativaEntity> by lazy {
        paraguayanLaws.map { law ->
            NormativaEntity(
                id = law.id,
                titulo = "${law.articleNumber} - ${law.title}",
                tipo = law.codeName,
                numero = law.articleNumber,
                fecha = law.vigenciaStatus,
                materia = law.field.name,
                texto = law.content,
                fuente = "${law.source} (${law.officialUrl})"
            )
        }
    }

    val seedJurisprudencias: List<JurisprudenciaEntity> by lazy {
        paraguayanLaws.mapNotNull { law ->
            law.jurisprudenceQuote?.let { quote ->
                JurisprudenciaEntity(
                    id = "jur-${law.id}",
                    normativaId = law.id,
                    tribunal = "Corte Suprema de Justicia / Tribunales del Paraguay",
                    numeroExpediente = "Referencia doctrinaria y jurisprudencial (${law.articleNumber})",
                    fecha = "Vigente",
                    resumen = law.title,
                    texto = quote,
                    fuente = "CSJ Jurisprudencia (csj.gov.py/jurisprudencia)"
                )
            }
        }
    }

    val seedWorkspaces: List<WorkspaceEntity> = listOf(
        WorkspaceEntity(
            id = "ws-general",
            tenantId = "firma-py-principal",
            nombre = "Estudio Principal Paraguay",
            area = "Litigios y Asesoría Corporativa",
            descripcion = "Espacio operativo principal con acceso controlado a legislación pública y expedientes asignados.",
            clientScope = "MULTI_AREA"
        ),
        WorkspaceEntity(
            id = "ws-investigacion",
            tenantId = "firma-py-principal",
            nombre = "Investigación Normativa PY",
            area = "Derecho Positivo y Jurisprudencia",
            descripcion = "Espacio aislado para investigación en Gaceta Oficial, BACN y CSJ sin datos confidenciales de clientes.",
            clientScope = "SOLO_CORPUS_PUBLICO"
        )
    )

    val seedPrompts: List<PromptTemplateEntity> = listOf(
        PromptTemplateEntity(
            id = "prm-control-demanda",
            titulo = "Control de Requisitos de Demanda (Art. 215 CPC)",
            materia = "Civil y Comercial",
            fuero = "Civil y Comercial",
            tarea = "Auditoría Procesal",
            contenidoPrompt = "Verifica punto por punto si el borrador cumple con todos los incisos del Art. 215 del Código Procesal Civil paraguayo, señalando omisiones con [PENDIENTE].",
            autor = "Equipo Procesal",
            version = 1,
            visibilidad = PromptVisibility.INSTITUCIONAL.name,
            evaluacionScore = 5,
            esFavorito = true
        ),
        PromptTemplateEntity(
            id = "prm-riesgos-contrato",
            titulo = "Auditoría de Cláusulas y Ley 6534/20",
            materia = "Contractual",
            fuero = "Civil y Comercial",
            tarea = "Revisión Contractual",
            contenidoPrompt = "Analiza el contrato bajo el Art. 715 del Código Civil Paraguayo y la Ley N° 6534/2020, detectando penalidades desproporcionadas, prórroga de jurisdicción y vacíos de datos personales.",
            autor = "Área Corporativa",
            version = 1,
            visibilidad = PromptVisibility.INSTITUCIONAL.name,
            evaluacionScore = 5,
            esFavorito = true
        ),
        PromptTemplateEntity(
            id = "prm-plazos-recursos",
            titulo = "Verificación de Plazos Recursivos CPC/CPT",
            materia = "Procesal",
            fuero = "Civil y Comercial",
            tarea = "Cálculo y Estrategia",
            contenidoPrompt = "Determina qué recurso procede, cuál es el plazo legal (reposición 3 días, apelación 5 días, inconstitucionalidad 9 días) y cómo aplica el Art. 145 CPC en días hábiles judiciales.",
            autor = "Equipo Litigios",
            version = 1,
            visibilidad = PromptVisibility.EQUIPO.name,
            evaluacionScore = 5,
            esFavorito = false
        ),
        PromptTemplateEntity(
            id = "prm-guarani-ciudadano",
            titulo = "Explicación Bilingüe Español / Guaraní Jurídico",
            materia = "Acceso a Justicia",
            fuero = "General",
            tarea = "Explicar",
            contenidoPrompt = "Explica los derechos aplicables y pasos procesales en castellano claro e incluye una síntesis comprensible en jopara/guaraní paraguayo sin deformar términos legales.",
            autor = "Innovación Legal",
            version = 1,
            visibilidad = PromptVisibility.INSTITUCIONAL.name,
            evaluacionScore = 4,
            esFavorito = false
        )
    )

    val seedKnowledgeArticles: List<KnowledgeArticleEntity> = listOf(
        KnowledgeArticleEntity(
            id = "knw-cpc-plazos",
            titulo = "Guía Interna de Cómputo de Plazos Procesales (Art. 145 y 147 CPC)",
            coleccion = CorpusCollection.D_CONOCIMIENTO_INSTITUCIONAL.code,
            fuero = "Civil y Comercial",
            jerarquiaFuente = SourceHierarchyType.DOCUMENTO_INSTITUCIONAL.name,
            contenido = "Los plazos fijados en días comienzan a correr al día siguiente hábil de la notificación (Art. 145 CPC). Se excluyen sábados, domingos, feriados nacionales y asuetos dispuestos por Acordada CSJ. Si un plazo por meses o corridos vence en día inhábil, se prorroga al primer día hábil siguiente (Art. 147 CPC).",
            fuenteOficial = "https://www.bacn.gov.py/leyes-paraguayas",
            autor = "Socio Director",
            revisor = "Director de Innovación Legal",
            version = 1,
            estadoWorkflow = KnowledgeWorkflowStatus.PUBLICADA.name
        ),
        KnowledgeArticleEntity(
            id = "knw-ley-7593-checklist",
            titulo = "Protocolo de Verificación Normativa: Ley N° 7593/2025 vs. Ley N° 6534/2020",
            coleccion = CorpusCollection.A_LEGISLACION_PUBLICA.code,
            fuero = "Constitucional",
            jerarquiaFuente = SourceHierarchyType.PUBLICACION_OFICIAL.name,
            contenido = "Antes de emitir dictámenes sobre obligaciones, vigencia o reglamentación de la Ley N° 7593/2025 de Protección Integral de Datos Personales, contrastar publicación oficial en Gaceta Oficial y BACN. Mientras se valida su reglamentación, mantener resguardo estricto bajo Ley N° 6534/2020 y Art. 135 CN.",
            fuenteOficial = "https://www.gacetaoficial.gov.py/",
            autor = "Investigador Jurídico",
            revisor = "Director de Innovación Legal",
            version = 1,
            estadoWorkflow = KnowledgeWorkflowStatus.PUBLICADA.name
        ),
        KnowledgeArticleEntity(
            id = "knw-contencioso-admisibilidad",
            titulo = "Checklist de Admisibilidad Contencioso-Administrativa (Ley N° 1462/35)",
            coleccion = CorpusCollection.D_CONOCIMIENTO_INSTITUCIONAL.code,
            fuero = "Contencioso Admin.",
            jerarquiaFuente = SourceHierarchyType.DOCUMENTO_INSTITUCIONAL.name,
            contenido = "Verificar agotamiento previo de la vía administrativa mediante recurso jerárquico o de reconsideración según carta orgánica aplicable, y cómputo estricto de 18 días hábiles desde la notificación del acto definitivo (Art. 4 Ley 1462/35).",
            fuenteOficial = "https://www.csj.gov.py/legislacion/",
            autor = "Investigador Jurídico",
            revisor = "",
            version = 1,
            estadoWorkflow = KnowledgeWorkflowStatus.EN_REVISION.name
        )
    )

    val seedWorkflows: List<WorkflowAutomationEntity> = listOf(
        WorkflowAutomationEntity(
            id = "wf-plazos-criticos",
            nombre = "Resumen Periódico de Vencimientos y Plazos Fatales",
            tipo = "VIGILANCIA_PLAZOS",
            descripcion = "Revisa la agenda local de plazos procesales CPC/CPT/CPP pendientes y genera un reporte consolidado de alertas críticas.",
            workspaceId = "ws-general",
            programacion = "Bajo demanda · Con aprobación humana obligatoria",
            estado = WorkflowExecutionStatus.PENDIENTE_APROBACION.name,
            requiereAprobacionHumana = true,
            creadoPor = "Sistema Royal Purple Tech",
            maxEjecucionesMes = 60
        ),
        WorkflowAutomationEntity(
            id = "wf-auditoria-citas",
            nombre = "Reporte de Consistencia de Citas y Normas Modificadas",
            tipo = "VERIFICACION_CORPUS",
            descripcion = "Audita el corpus normativo local y documentos en estado BORRADOR_IA para detectar citas con estado NO_VERIFICADO o MODIFICADO.",
            workspaceId = "ws-investigacion",
            programacion = "Bajo demanda · Con aprobación humana obligatoria",
            estado = WorkflowExecutionStatus.PENDIENTE_APROBACION.name,
            requiereAprobacionHumana = true,
            creadoPor = "Investigación Normativa",
            maxEjecucionesMes = 40
        )
    )

    val honestConnectorStatuses: List<IntegrationConnectorStatus> = listOf(
        IntegrationConnectorStatus(
            id = "conn-gemini",
            name = "Firebase AI Logic (Gemini)",
            category = "Modelos IA, Grounding Web y TTS",
            isActive = true,
            statusBadge = "Activo en app",
            technicalDetail = "Conectado mediante Firebase.ai (Chat Streaming, Google Search Grounding, Thinking HIGH, Esquemas JSON y TTS)."
        ),
        IntegrationConnectorStatus(
            id = "conn-auth-firestore",
            name = "Firebase Auth & Firestore + Room",
            category = "Autenticación y Persistencia Híbrida",
            isActive = true,
            statusBadge = "Activo en app",
            technicalDetail = "Google Sign-In vía CredentialManager, caché offline Room SQLite v3 y sincronización Firestore con App Check."
        ),
        IntegrationConnectorStatus(
            id = "conn-firecrawl",
            name = "Motor Firecrawl (Rastreo Oficial PY)",
            category = "Fuentes Externas / Scraping",
            isActive = false,
            statusBadge = "Pendiente de backend / API key",
            technicalDetail = "Requiere endpoint backend seguro y FIRECRAWL_API_KEY fuera del cliente móvil. Se utilizan enlaces directos y Search Grounding mientras tanto."
        ),
        IntegrationConnectorStatus(
            id = "conn-csj-ej",
            name = "Expediente Judicial Electrónico CSJ (apps.csj.gov.py)",
            category = "Conector Judicial Oficial",
            isActive = false,
            statusBadge = "Acceso web externo / Sin API pública",
            technicalDetail = "La CSJ no expone API REST pública para ingesta automática autenticada; la apertura se realiza hacia el portal oficial."
        ),
        IntegrationConnectorStatus(
            id = "conn-firma-cualificada",
            name = "Prestador de Firma Electrónica Cualificada (Ley 6822/21)",
            category = "Firma Digital / PSC",
            isActive = false,
            statusBadge = "Pendiente de integración PSC",
            technicalDetail = "La app genera integridad SHA-256 y aprobación interna de revisión; no sustituye la firma cualificada emitida por un PSC habilitado."
        ),
        IntegrationConnectorStatus(
            id = "conn-video-pipeline",
            name = "Procesamiento de Video Largo / Transcripción Backend",
            category = "Multimodal Avanzado",
            isActive = false,
            statusBadge = "Requiere backend cloud",
            technicalDetail = "Audio, imágenes, PDF, DOCX y TXT se procesan localmente o vía Gemini; archivos de video extensos requieren pipeline servidor."
        ),
        IntegrationConnectorStatus(
            id = "conn-whatsapp-m365",
            name = "WhatsApp Business / Microsoft 365 / Google Workspace",
            category = "Mensajería y Ofimática Externa",
            isActive = false,
            statusBadge = "Pendiente de OAuth / Webhook",
            technicalDetail = "Requiere aprobación explícita y credenciales empresariales para envíos externos automatizados."
        )
    )

    val paraguayanTemplates: List<TemplateEntity> = listOf(
        TemplateEntity(
            id = "tpl-demanda-ordinaria",
            nombre = "Demanda Civil Ordinaria (Art. 215 CPC)",
            tipo = "DEMANDA",
            variablesCsv = "JUZGADO,ABOGADO,MATRICULA_CSJ,CLIENTE,CEDULA_CLIENTE,DOMICILIO_CLIENTE,DEMANDADO,DOMICILIO_DEMANDADO,OBJETO_DEMANDA,HECHOS,FUNDAMENTO_LEGAL,PETITORIO",
            contenidoTemplate = """
OBJETO: PROMOVER DEMANDA ORDINARIA DE {{OBJETO_DEMANDA}}.

SEÑOR JUEZ DE PRIMERA INSTANCIA EN LO CIVIL Y COMERCIAL DE {{JUZGADO}}:

{{ABOGADO}}, Abogado con Matrícula de la C.S.J. N° {{MATRICULA_CSJ}}, en nombre y representación de {{CLIENTE}}, con C.I. N° {{CEDULA_CLIENTE}}, con domicilio real en {{DOMICILIO_CLIENTE}}, constituyendo domicilio procesal dentro del radio urbano del Juzgado, a V.S. respetuosamente digo:

I. PERSONERÍA Y OBJETO:
Que, cumpliendo expresas instrucciones de mi mandante, vengo a promover formal DEMANDA DE CONOCIMIENTO ORDINARIO contra {{DEMANDADO}}, con domicilio en {{DOMICILIO_DEMANDADO}}, por {{OBJETO_DEMANDA}}, conforme a los hechos y fundamentos de derecho que paso a exponer.

II. DE LOS HECHOS:
{{HECHOS}}

III. DEL DERECHO:
Fundo la presente acción en las disposiciones legales vigentes de la República del Paraguay: {{FUNDAMENTO_LEGAL}}, así como en los Arts. 215, 396 y concordantes del Código Procesal Civil (Ley N° 1337/88) y Art. 16 de la Constitución Nacional.

IV. PETITORIO:
{{PETITORIO}}
1. Tenerme por presentado en el carácter invocado y por constituido el domicilio procesal.
2. Admitir la presente demanda y correr traslado a la parte demandada por el plazo de ley (18 días hábiles, Art. 396 CPC).
3. Oportunamente, previo los trámites de rigor, dictar Sentencia Definitiva haciendo lugar a la demanda en todas sus partes, con costas.

PROVEER DE CONFORMIDAD,
SERÁ JUSTICIA.

_______________________________
{{ABOGADO}} — Mat. C.S.J. N° {{MATRICULA_CSJ}}
            """.trimIndent()
        ),
        TemplateEntity(
            id = "tpl-contestacion-prescripcion",
            nombre = "Contestación de Demanda c/ Excepción de Prescripción (Art. 396 y 403 CPC)",
            tipo = "ESCRITO_PROCESAL",
            variablesCsv = "JUZGADO,ABOGADO,MATRICULA_CSJ,CLIENTE,CARATULA,EXPEDIENTE_NRO,ARGUMENTO_PRESCRIPCION,FUNDAMENTO_FONDO",
            contenidoTemplate = """
OBJETO: CONTESTAR TRASLADO DE DEMANDA Y OPONER EXCEPCIÓN DE PRESCRIPCIÓN LIBERATORIA.

SEÑOR JUEZ DE {{JUZGADO}}:

{{ABOGADO}}, Abogado con Matrícula C.S.J. N° {{MATRICULA_CSJ}}, en representación de {{CLIENTE}}, en los autos caratulados: "{{CARATULA}}" (Expediente N° {{EXPEDIENTE_NRO}}), a V.S. respetuosamente digo:

I. OBJETO:
Que, en tiempo y forma oportunos conforme a los Arts. 145 y 396 del Código Procesal Civil, vengo a contestar el traslado de la demanda promovida contra mi representado y a oponer de previo y especial pronunciamiento la excepción prevista en el Art. 403 inc. g) del C.P.C.

II. EXCEPCIÓN DE PRESCRIPCIÓN LIBERATORIA (Art. 403 inc. g CPC y Art. 659 CC):
{{ARGUMENTO_PRESCRIPCION}}

III. CONTESTACIÓN EN SUBSIDIO:
{{FUNDAMENTO_FONDO}}

IV. PETITORIO:
1. Tener por contestada la demanda en tiempo oportuno.
2. Correr traslado de la excepción de prescripción opuesta a la parte actora.
3. Hacer lugar a la excepción de prescripción o, en su defecto, rechazar la demanda en todas sus partes, con expresa imposición de costas.

PROVEER DE CONFORMIDAD,
SERÁ JUSTICIA.

_______________________________
{{ABOGADO}} — Mat. C.S.J. N° {{MATRICULA_CSJ}}
            """.trimIndent()
        ),
        TemplateEntity(
            id = "tpl-contrato-servicios",
            nombre = "Contrato Privado de Prestación de Servicios Profesionales (Art. 715 CC)",
            tipo = "CONTRATO",
            variablesCsv = "CIUDAD,FECHA,LOCATARIO,DOC_LOCATARIO,DOMICILIO_LOCATARIO,PRESTADOR,DOC_PRESTADOR,DOMICILIO_PRESTADOR,OBJETO_SERVICIO,HONORARIOS_GS,PLAZO_MESES",
            contenidoTemplate = """
CONTRATO PRIVADO DE PRESTACIÓN DE SERVICIOS PROFESIONALES

En la ciudad de {{CIUDAD}}, República del Paraguay, a los {{FECHA}}, entre {{LOCATARIO}}, con C.I./R.U.C. N° {{DOC_LOCATARIO}}, domiciliado en {{DOMICILIO_LOCATARIO}}, en adelante EL COMITENTE, y {{PRESTADOR}}, con C.I./R.U.C. N° {{DOC_PRESTADOR}}, domiciliado en {{DOMICILIO_PRESTADOR}}, en adelante EL PRESTADOR, convienen celebrar el presente Contrato de Prestación de Servicios regido por el Código Civil Paraguayo (Ley N° 1183/85, Art. 715 y concordantes):

CLÁUSULA PRIMERA (OBJETO): EL PRESTADOR se obliga a ejecutar a favor de EL COMITENTE los siguientes servicios profesionales de carácter independiente: {{OBJETO_SERVICIO}}.

CLÁUSULA SEGUNDA (PLAZO): El presente contrato tendrá una vigencia de {{PLAZO_MESES}} meses contados a partir de la suscripción del presente instrumento.

CLÁUSULA TERCERA (HONORARIOS Y FORMA DE PAGO): En concepto de contraprestación, EL COMITENTE abonará la suma de Guaraníes {{HONORARIOS_GS}}, contra entrega de factura legal vigente emitida conforme a las normas de la DNIT.

CLÁUSULA CUARTA (CONFIDENCIALIDAD Y PROTECCIÓN DE DATOS): Las partes se obligan a mantener estricta reserva sobre la información confidencial y datos personales tratados, en cumplimiento de la Ley N° 6534/2020.

CLÁUSULA QUINTA (JURISDICCIÓN Y DOMICILIO): Para cualquier divergencia derivada de la interpretación o ejecución de este contrato, las partes se someten a la competencia de los Juzgados y Tribunales Ordinarios de {{CIUDAD}}, constituyendo domicilios especiales en los indicados en el encabezamiento.

En prueba de conformidad, se firman dos ejemplares de un mismo tenor y a un solo efecto.

___________________________          ___________________________
EL COMITENTE                         EL PRESTADOR
            """.trimIndent()
        ),
        TemplateEntity(
            id = "tpl-nda-confidencialidad",
            nombre = "Acuerdo de Confidencialidad / NDA (Ley 6534/2020 y CC)",
            tipo = "NDA",
            variablesCsv = "CIUDAD,FECHA,PARTE_DIVULGANTE,DOC_DIVULGANTE,PARTE_RECEPTORA,DOC_RECEPTORA,PROPOSITO,VIGENCIA_ANOS",
            contenidoTemplate = """
ACUERDO DE CONFIDENCIALIDAD Y NO DIVULGACIÓN (NDA)

En la ciudad de {{CIUDAD}}, República del Paraguay, en fecha {{FECHA}}, entre {{PARTE_DIVULGANTE}} (Doc./RUC N° {{DOC_DIVULGANTE}}) y {{PARTE_RECEPTORA}} (Doc./RUC N° {{DOC_RECEPTORA}}), acuerdan suscribir el presente Acuerdo de Confidencialidad:

1. FINALIDAD: Las partes intercambiarán información técnica, comercial o jurídica reservada exclusivamente para: {{PROPOSITO}}.
2. OBLIGACIÓN DE RESERVA: LA PARTE RECEPTORA se compromete a proteger la información con el mismo grado de diligencia que emplea para su propia información confidencial, abstenerse de divulgarla a terceros sin autorización escrita y cumplir con la Ley N° 6534/2020 de Protección de Datos Personales.
3. PLAZO DE VIGENCIA: Las obligaciones de confidencialidad subsistirán durante {{VIGENCIA_ANOS}} años desde la firma del presente acuerdo.
4. INCUMPLIMIENTO: La violación del deber de confidencialidad habilitará el reclamo de daños y perjuicios conforme al Art. 1834 del Código Civil Paraguayo, sin perjuicio de las acciones penales pertinentes.
5. JURISDICCIÓN: Se pacta la jurisdicción de los Tribunales de {{CIUDAD}}, República del Paraguay.

Firman de conformidad dos ejemplares de igual tenor.
            """.trimIndent()
        ),
        TemplateEntity(
            id = "tpl-poder-general",
            nombre = "Minuta de Poder General para Asuntos Judiciales",
            tipo = "PODER",
            variablesCsv = "CIUDAD,PODERDANTE,CEDULA_PODERDANTE,DOMICILIO_PODERDANTE,APODERADO,MATRICULA_CSJ,ALCANCE_FACULTADES",
            contenidoTemplate = """
MINUTA PARA ESCRITURA PÚBLICA DE PODER GENERAL PARA ASUNTOS JUDICIALES

SEÑOR ESCRIBANO PÚBLICO:
Sírvase extender en su Registro de Escrituras Públicas una de PODER GENERAL PARA ASUNTOS JUDICIALES Y ADMINISTRATIVOS que otorga {{PODERDANTE}}, con C.I. N° {{CEDULA_PODERDANTE}}, domiciliado en {{DOMICILIO_PODERDANTE}}, a favor del Abogado {{APODERADO}}, con Matrícula de la Corte Suprema de Justicia N° {{MATRICULA_CSJ}}, para que en su nombre y representación intervenga ante todos los Juzgados, Tribunales de la República del Paraguay, Corte Suprema de Justicia y reparticiones administrativas.

FACULTADES CONFERIDAS:
{{ALCANCE_FACULTADES}}
Se confieren amplias facultades para promover y contestar demandas, oponer excepciones, ofrecer y diligenciar pruebas, interponer recursos ordinarios y extraordinarios, transigir, desistir, conciliar, percibir sumas judiciales y sustituir este poder conforme al Código Civil y Código de Organización Judicial (Ley N° 879/81).

{{CIUDAD}}, República del Paraguay.
            """.trimIndent()
        ),
        TemplateEntity(
            id = "tpl-intimacion-carta",
            nombre = "Carta Documento / Colacionado de Intimación",
            tipo = "CARTA_INTIMACION",
            variablesCsv = "CIUDAD,FECHA,REMITENTE,DOC_REMITENTE,DESTINATARIO,DOMICILIO_DESTINATARIO,HECHO_INCUMPLIMIENTO,PLAZO_HORAS_DIAS",
            contenidoTemplate = """
TELEGRAMA COLACIONADO / NOTIFICACIÓN FEHACIENTE DE INTIMACIÓN

Lugar y Fecha: {{CIUDAD}}, {{FECHA}}
De: {{REMITENTE}} (C.I./RUC N° {{DOC_REMITENTE}})
Para: {{DESTINATARIO}} — Domicilio: {{DOMICILIO_DESTINATARIO}}

Por la presente, INTIMO a Ud. de manera formal y fehaciente a fin de que en el plazo perentorio de {{PLAZO_HORAS_DIAS}} proceda a regularizar y cumplir con: {{HECHO_INCUMPLIMIENTO}}.

Transcurrido dicho término sin respuesta satisfactoria ni cumplimiento efectivo, se tendrá por constituida la mora de pleno derecho y se iniciarán las acciones judiciales civiles, laborales o administrativas correspondientes ante los Tribunales competentes de la República del Paraguay, con reclamo de daños, perjuicios, intereses y costas.

Queda Ud. debidamente notificado.

_______________________________
{{REMITENTE}}
            """.trimIndent()
        )
    )
}
