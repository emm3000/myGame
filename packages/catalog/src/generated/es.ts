export const locale = 'es'
export const authEmail = (): string => `Correo`
export const authLanguageEn = (): string => `English`
export const authLanguageEs = (): string => `Español`
export const authPassword = (): string => `Contraseña`
export const authSending = (): string => `Enviando`
export const authSignInForgotPassword = (): string => `¿Has olvidado tu contraseña?`
export const authSignInSubmit = (): string => `Entrar`
export const authSignInSwitchLink = (): string => `Crea tu cuenta`
export const authSignInSwitchPrompt = (): string => `¿Aún no tienes cuenta?`
export const authSignInTitle = (): string => `Entra en tu pueblo`
export const authSignUpPasswordHint = (): string => `Al menos 8 caracteres.`
export const authSignUpScaffoldChange = (): string => `Puedes cambiarlo cuando quieras en Ajustes.`
export const authSignUpSubmit = (): string => `Crear cuenta`
export const authSignUpSwitchLink = (): string => `Entra`
export const authSignUpSwitchPrompt = (): string => `¿Ya tienes cuenta?`
export const authSignUpTitle = (): string => `Crea tu cuenta`
export const authTagline = (): string => `Aprende inglés mientras tu pueblo crece.`
export const holdoutCheckDone = (): string => `Gracias. Tus respuestas están guardadas.`
export const holdoutCheckDueLine = ({ band, week }: { readonly band: string | number; readonly week: string | number }): string => `Banda ${String(band)}, semana ${String(week)}: una prueba con palabras que estudiaste y palabras que se apartaron. Tu resultado no cambia tus lecciones.`
export const holdoutCheckFailed = (): string => `No hemos podido leer tu prueba.`
export const holdoutCheckLoading = (): string => `Estamos leyendo tu prueba…`
export const holdoutCheckRefusalInvalid = (): string => `No hemos podido guardar tus respuestas.`
export const holdoutCheckRefused = (): string => `Esta prueba no está abierta ahora.`
export const holdoutCheckSend = (): string => `Enviar tus respuestas`
export const holdoutCheckSkip = (): string => `Saltar la prueba`
export const holdoutCheckSkipLine = (): string => `Tus lecciones son las mismas tanto si la haces como si la saltas.`
export const holdoutCheckSkipped = (): string => `Saltaste esta prueba.`
export const holdoutCheckStart = (): string => `Empezar la prueba`
export const holdoutCheckTitle = (): string => `Prueba de palabras`
export const mailResetSubject = (): string => `Cambia tu contraseña`
export const mailResetText = ({ link }: { readonly link: string | number }): string => `Alguien ha pedido cambiar tu contraseña de Townword. Si fuiste tú, abre este enlace y elige una nueva:\n\n${String(link)}\n\nEl enlace vale una hora y una sola vez.\n\nSi no pediste nada, ignora este correo: tu contraseña sigue siendo la misma.`
export const mailVerificationSubject = (): string => `Confirma tu correo`
export const mailVerificationText = ({ link }: { readonly link: string | number }): string => `Confirma que este correo es el de tu pueblo abriendo este enlace:\n\n${String(link)}\n\nEl enlace vale 24 horas y una sola vez. Si caduca, pide otro desde tu pueblo.\n\nSi no has fundado ningún pueblo, ignora este correo.`
export const mapArea = ({ area }: { readonly area: string | number }): string => `Zona ${String(area)}`
export const mapBackToOwnArea = (): string => `Volver a tu zona`
export const mapCleanUpAction = (): string => `Limpiar los residuos`
export const mapCleanUpActionTo = ({ site }: { readonly site: string | number }): string => `Limpiar los residuos del sitio ${String(site)}`
export const mapCleanUpShort = (): string => `Tu equipo no puede limpiar todos estos residuos. Envía más trabajadores o camiones.`
export const mapCleanUpTeam = ({ strength }: { readonly strength: string | number }): string => `Tu equipo: ${String(strength)}`
export const mapCleanUpTitle = ({ site }: { readonly site: string | number }): string => `Limpieza en el sitio ${String(site)}`
export const mapCleanUpOutTitle = (): string => `Limpieza de residuos`
export const mapFree = (): string => `Libre`
export const mapJobAtHome = ({ count }: { readonly count: string | number }): string => `${String(count)} en casa`
export const mapJobCountNeeded = (): string => `Envía un número entero: 0, 1, 2 o más.`
export const mapJobHours = (): string => `Horas de trabajo`
export const mapJobHoursNeeded = (): string => `Trabaja 1 hora o más.`
export const mapJobPay = ({ amounts }: { readonly amounts: string | number }): string => `Este trabajo paga ${String(amounts)}`
export const mapJobSend = (): string => `Enviar el equipo`
export const mapJobTitle = ({ site }: { readonly site: string | number }): string => `Trabajo en el sitio ${String(site)}`
export const mapJobTrucks = (): string => `Camiones a enviar`
export const mapJobWorkers = (): string => `Trabajadores a enviar`
export const mapJobOutCallBack = (): string => `Llamar de vuelta al equipo`
export const mapJobOutCalledBack = (): string => `Llamado de vuelta, volviendo`
export const mapJobOutOutbound = (): string => `En camino`
export const mapJobOutPay = ({ amounts }: { readonly amounts: string | number }): string => `Pago: ${String(amounts)}`
export const mapJobOutReturning = (): string => `Volviendo`
export const mapJobOutSite = ({ area, region, site }: { readonly area: string | number; readonly region: string | number; readonly site: string | number }): string => `Región ${String(region)}, zona ${String(area)}, sitio ${String(site)}`
export const mapJobOutTeam = ({ trucks, workers }: { readonly trucks: number; readonly workers: number }): string => `Tu equipo: ${workers === 1 ? `1 trabajador` : `${String(workers)} trabajadores`}, ${trucks === 1 ? `1 camión` : `${String(trucks)} camiones`}`
export const mapJobOutTitle = (): string => `Trabajo`
export const mapJobOutWorking = (): string => `Trabajando`
export const mapLoading = (): string => `Estamos leyendo el mapa…`
export const mapNext = (): string => `Zona siguiente`
export const mapOwnTown = (): string => `Tu pueblo`
export const mapPrevious = (): string => `Zona anterior`
export const mapRowLink = (): string => `Ir al mapa`
export const mapSendTeam = (): string => `Enviar un equipo`
export const mapSendTeamTo = ({ site }: { readonly site: string | number }): string => `Enviar un equipo al sitio ${String(site)}`
export const mapSite = ({ site }: { readonly site: string | number }): string => `Sitio ${String(site)}`
export const mapTitle = (): string => `Mapa`
export const mapWasteAmount = ({ waste }: { readonly waste: string | number }): string => `Residuos: ${String(waste)}`
export const mapWasteSize = ({ size }: { readonly size: string | number }): string => `Sitio con residuos, tamaño ${String(size)}`
export const namesHiresTruck = (): string => `Camiones`
export const namesHiresWorker = (): string => `Trabajadores`
export const namesPlacesFactory = (): string => `Fábrica`
export const namesPlacesFarm = (): string => `Granja`
export const namesPlacesHomes = (): string => `Hogares`
export const namesPlacesOffice = (): string => `Oficina`
export const namesPlacesPowerStation = (): string => `Central eléctrica`
export const namesPlacesSchool = (): string => `Escuela`
export const namesPlacesStorage = (): string => `Almacén`
export const namesSeasonsFall = (): string => `otoño`
export const namesSeasonsSpring = (): string => `primavera`
export const namesSeasonsSummer = (): string => `verano`
export const namesSeasonsWinter = (): string => `invierno`
export const namesTerrainsFields = (): string => `Campos`
export const namesTerrainsHills = (): string => `Colinas`
export const namesTerrainsRiver = (): string => `Río`
export const namesTownResourcesFood = (): string => `comida`
export const namesTownResourcesMaterial = (): string => `material`
export const namesTownResourcesMoney = (): string => `dinero`
export const namesTownResourcesPower = (): string => `energía`
export const newsLoading = (): string => `Estamos leyendo las noticias…`
export const newsNone = (): string => `No hay noticias.`
export const newsTitle = (): string => `Noticias del pueblo`
export const passwordResetNewPasswordChanged = (): string => `Tu contraseña ha cambiado y hemos cerrado todas tus sesiones.`
export const passwordResetNewPasswordNewLink = (): string => `Pedir otro enlace`
export const passwordResetNewPasswordPassword = (): string => `Contraseña nueva`
export const passwordResetNewPasswordPasswordHint = (): string => `Al menos 8 caracteres.`
export const passwordResetNewPasswordSubmit = (): string => `Cambiar la contraseña`
export const passwordResetNewPasswordTitle = (): string => `Elige una contraseña nueva`
export const passwordResetRequestConfirmation = (): string => `Si ese correo tiene una cuenta y está confirmado, te llegará un enlace que vale una hora.`
export const passwordResetRequestSubmit = (): string => `Enviar enlace`
export const passwordResetRequestTitle = (): string => `Recupera tu contraseña`
export const placementBand = ({ band }: { readonly band: string | number }): string => `Banda ${String(band)}`
export const placementChoose = (): string => `Elige un significado para seguir.`
export const placementClosedNone = (): string => `No tienes ninguna prueba de nivel pendiente. Tus lecciones te esperan en la escuela.`
export const placementFailed = (): string => `No hemos podido leer tu prueba de nivel.`
export const placementLoading = (): string => `Estamos leyendo tu prueba de nivel…`
export const placementNext = (): string => `Siguiente`
export const placementNotPlacedOut = (): string => `No superada.`
export const placementOfferLine = (): string => `¿Ya sabes algo de inglés? Una prueba corta te deja empezar más adelante.`
export const placementOfferLink = (): string => `Hacer la prueba de nivel`
export const placementOfferResumeLink = (): string => `Seguir con la prueba de nivel`
export const placementOfferedLine = (): string => `Verás palabras en inglés de una en una y elegirás qué significa cada una. Si conoces casi todas las de una banda, sus lecciones cuentan como sabidas y te las saltas. Solo puedes hacerla una vez.`
export const placementOfferedSkipLine = (): string => `Si la saltas, empiezas por la lección 1.`
export const placementPlacedOut = (): string => `Superada: sus lecciones cuentan como sabidas.`
export const placementProgress = ({ number, total }: { readonly number: string | number; readonly total: string | number }): string => `Palabra ${String(number)} de ${String(total)}`
export const placementPrompt = (): string => `¿Qué significa?`
export const placementResultBand = ({ band, score }: { readonly band: string | number; readonly score: number }): string => `Banda ${String(band)}: ${score === 1 ? `1 acierto` : `${String(score)} aciertos`}`
export const placementResultTitle = (): string => `Tu resultado`
export const placementRetry = (): string => `Volver a intentarlo`
export const placementSendBand = ({ band }: { readonly band: string | number }): string => `Enviar la banda ${String(band)}`
export const placementSending = (): string => `Enviando…`
export const placementSkip = (): string => `Saltar la prueba`
export const placementStart = (): string => `Empezar la prueba`
export const placementTitle = (): string => `Prueba de nivel`
export const placementWaitForOther = (): string => `Espera a que se envíe tu otra elección.`
export const refusalAreaNotFound = (): string => `Esa zona está más allá del final del mapa.`
export const refusalBlankTownName = (): string => `Escribe un nombre para tu pueblo.`
export const refusalBuildingWorkNotFound = ({ level }: { readonly level: string | number }): string => `La obra del nivel ${String(level)} ya no está en la lista. Quizá ya terminó.`
export const refusalEmailTaken = (): string => `Ya hay una cuenta con ese correo. Entra con ella o usa otro correo.`
export const refusalFeedbackBudgetSpent = (): string => `Ya usaste las revisiones de frases de hoy. Inténtalo más tarde.`
export const refusalHintOnRecognition = (): string => `Esta palabra se elige entre opciones y no lleva pista. La pista llega cuando toca escribirla.`
export const refusalHiringOrderNotFound = (): string => `Esta contratación ya terminó.`
export const refusalHiringSlotBusy = (): string => `Ya tienes una contratación en curso. Espera a que termine.`
export const refusalInvalidCredentials = (): string => `El correo o la contraseña no son correctos.`
export const refusalInvalidTeam = (): string => `Elige al menos un trabajador o un camión para el equipo.`
export const refusalJobAlreadyReturning = (): string => `Tu equipo ya está volviendo.`
export const refusalJobHoursOutOfRange = ({ maxHours }: { readonly maxHours: string | number }): string => `Un trabajo dura de 1 a ${String(maxHours)} horas.`
export const refusalJobNotFound = (): string => `Este trabajo ya terminó.`
export const refusalJobSiteOutOfBounds = (): string => `Ese sitio no está en el mapa.`
export const refusalJobToOwnSite = (): string => `Ese sitio es tu pueblo. Elige otro sitio.`
export const refusalLearningCapNextWordDue = ({ cardsInLearning, learningCap, timeLeft }: { readonly cardsInLearning: string | number; readonly learningCap: string | number; readonly timeLeft: string | number }): string => `Palabras en aprendizaje: ${String(cardsInLearning)} de ${String(learningCap)}. La siguiente se repasa en ${String(timeLeft)}.`
export const refusalLearningCapReached = ({ cardsInLearning, learningCap }: { readonly cardsInLearning: string | number; readonly learningCap: string | number }): string => `Palabras en aprendizaje: ${String(cardsInLearning)} de ${String(learningCap)}. Repásalas antes de empezar otra lección.`
export const refusalLessonAlreadyStudied = (): string => `Ya estudiaste esa lección: sus palabras están en tu repaso.`
export const refusalLessonSchoolTooLow = (): string => `Esa lección necesita una escuela de más nivel. Súbela primero.`
export const refusalLessonStudyNotFound = (): string => `La escuela ya no estudia esa lección. No queda nada que parar.`
export const refusalLessonUnderStudy = (): string => `La escuela ya está estudiando esa lección. Espera a que termine.`
export const refusalMailNotSent = (): string => `No hemos podido enviarlo.`
export const refusalMalformedEmail = (): string => `Escribe un correo válido, como nombre@ejemplo.com.`
export const refusalNoWasteYet = (): string => `Ese sitio está limpio por ahora. Vuelve más tarde.`
export const refusalNotAWasteSite = (): string => `Ese sitio no tiene residuos. Elige un sitio con residuos.`
export const refusalNotEnoughHiresAtHome = ({ atHome, count, hire }: { readonly atHome: string | number; readonly count: number; readonly hire: 'worker' | 'truck' }): string => `${hire === 'worker' ? `${count === 1 ? `El equipo necesita 1 trabajador` : `El equipo necesita ${String(count)} trabajadores`} y tienes ${String(atHome)} en casa.` : hire === 'truck' ? `${count === 1 ? `El equipo necesita 1 camión` : `El equipo necesita ${String(count)} camiones`} y tienes ${String(atHome)} en casa.` : `${count === 1 ? `El equipo necesita 1 camión` : `El equipo necesita ${String(count)} camiones`} y tienes ${String(atHome)} en casa.`}`
export const refusalNotEnoughPeople = ({ freePeople, requiredPeople }: { readonly freePeople: string | number; readonly requiredPeople: number }): string => `Esta obra necesita ${requiredPeople === 1 ? `1 persona libre` : `${String(requiredPeople)} personas libres`} y tienes ${String(freePeople)}. Sube el nivel de tus hogares.`
export const refusalNotEnoughResources = (): string => `No tienes recursos suficientes para esta obra. Espera a que crezcan tus reservas.`
export const refusalNotEnoughWords = ({ held, needed, standing }: { readonly held: string | number; readonly needed: string | number; readonly standing: 'stable' | 'retained' }): string => `Este nivel necesita ${String(needed)} palabras ${standing === 'stable' ? `fuera de aprendizaje` : standing === 'retained' ? `aprendidas` : `aprendidas`} y tienes ${String(held)}. Estudia lecciones nuevas y repasa las palabras que te tocan.`
export const refusalOfficeTooLow = ({ officeLevel, requiredOfficeLevel }: { readonly officeLevel: string | number; readonly requiredOfficeLevel: string | number }): string => `Tu oficina está en nivel ${String(officeLevel)} y esta contratación necesita el nivel ${String(requiredOfficeLevel)}.`
export const refusalOwnSentenceRefused = ({ fault }: { readonly fault: 'blank' | 'tooLong' | 'noLetter' | 'notLatin' }): string => `${fault === 'blank' ? `Escribe una frase primero.` : fault === 'tooLong' ? `Escribe 200 caracteres o menos.` : fault === 'noLetter' ? `Escribe tu frase con palabras.` : fault === 'notLatin' ? `Escribe tu frase con letras del inglés.` : `Escribe tu frase con letras del inglés.`}`
export const refusalPlayerAlreadyHoldsTown = (): string => `Ya tienes un pueblo. Solo puedes tener uno.`
export const refusalReviewNotDue = (): string => `Esa palabra aún no toca repasarla. Vuelve al repaso para ver las que sí.`
export const refusalSentenceFeedbackUnavailable = (): string => `La revisión no está disponible ahora. Tu frase no se revisó. Inténtalo más tarde.`
export const refusalSiteHeld = (): string => `En ese sitio hay otro pueblo. Elige un sitio libre.`
export const refusalStudySlotBusy = (): string => `La biblioteca ya tiene un estudio en marcha. Espera a que termine.`
export const refusalTeamAlreadyOut = (): string => `Tu equipo ya está fuera. Espera a que vuelva.`
export const refusalTokenInvalid = (): string => `Ese enlace no vale: ha caducado, ya se ha usado o nunca se envió. Pide otro.`
export const refusalTopLevelReached = ({ level }: { readonly level: string | number }): string => `Este edificio ya está en su nivel más alto, el ${String(level)}.`
export const refusalTownNotFound = (): string => `Aún no tienes pueblo. Ponle nombre para fundarlo.`
export const refusalUnexpected = (): string => `No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.`
export const refusalUnknownChoice = (): string => `Esa opción ya no está en la tarjeta. Vuelve al repaso para verla de nuevo.`
export const refusalUnknownWord = (): string => `Esa palabra no está en tus lecciones. Vuelve al repaso.`
export const refusalWaitingListFull = ({ cap }: { readonly cap: number }): string => `${cap === 1 ? `La lista de espera ya tiene 1 obra.` : `La lista de espera ya tiene ${String(cap)} obras.`} Espera a que termine alguna.`
export const refusalWeakPassword = (): string => `Tu contraseña necesita al menos 8 caracteres.`
export const refusalWordNotHeld = (): string => `Esa palabra no está en tus lecciones. Vuelve al repaso.`
export const refusalHiringNotEnoughPeople = ({ freePeople, requiredPeople }: { readonly freePeople: string | number; readonly requiredPeople: number }): string => `Esta contratación necesita ${requiredPeople === 1 ? `1 persona libre` : `${String(requiredPeople)} personas libres`} y tienes ${String(freePeople)}. Sube el nivel de tus hogares.`
export const refusalHiringNotEnoughResources = (): string => `No tienes recursos suficientes para esta contratación. Espera a que crezcan tus reservas.`
export const reportNewsAll = (): string => `Leer todas las noticias`
export const reportNewsBecameCity = (): string => `Tu pueblo ahora es una ciudad.`
export const reportNewsBuildingWorkFinished = ({ level, place }: { readonly level: string | number; readonly place: string | number }): string => `${String(place)}: ahora en nivel ${String(level)}.`
export const reportNewsBuildingWorkStopped = ({ level, place }: { readonly level: string | number; readonly place: string | number }): string => `Paraste la obra: ${String(place)}, nivel ${String(level)}.`
export const reportNewsCleanUpDone = ({ area, region, site }: { readonly area: string | number; readonly region: string | number; readonly site: string | number }): string => `Tu equipo limpió los residuos de la región ${String(region)}, zona ${String(area)}, sitio ${String(site)}.`
export const reportNewsCleanUpFailed = ({ area, region, site }: { readonly area: string | number; readonly region: string | number; readonly site: string | number }): string => `Tu equipo no pudo limpiar los residuos de la región ${String(region)}, zona ${String(area)}, sitio ${String(site)}.`
export const reportNewsClose = (): string => `Cerrar las noticias`
export const reportNewsHiringDeliveredTruck = ({ count }: { readonly count: number }): string => `${count === 1 ? `Contrataste 1 camión.` : `Contrataste ${String(count)} camiones.`}`
export const reportNewsHiringDeliveredWorker = ({ count }: { readonly count: number }): string => `${count === 1 ? `Contrataste 1 trabajador.` : `Contrataste ${String(count)} trabajadores.`}`
export const reportNewsHiringStoppedTruck = ({ count, delivered }: { readonly count: string | number; readonly delivered: number }): string => `Paraste la contratación de camiones: ${delivered === 1 ? `llegó 1` : `llegaron ${String(delivered)}`} de ${String(count)}.`
export const reportNewsHiringStoppedWorker = ({ count, delivered }: { readonly count: string | number; readonly delivered: number }): string => `Paraste la contratación de trabajadores: ${delivered === 1 ? `llegó 1` : `llegaron ${String(delivered)}`} de ${String(count)}.`
export const reportNewsJobBack = ({ area, region, site }: { readonly area: string | number; readonly region: string | number; readonly site: string | number }): string => `Tu equipo volvió de la región ${String(region)}, zona ${String(area)}, sitio ${String(site)}.`
export const reportNewsJobCalledBack = ({ area, region, site }: { readonly area: string | number; readonly region: string | number; readonly site: string | number }): string => `Llamaste de vuelta a tu equipo de la región ${String(region)}, zona ${String(area)}, sitio ${String(site)}.`
export const reportNewsLessonStopped = (): string => `Paraste el estudio de una lección.`
export const reportNewsLessonStudied = (): string => `Estudiaste una lección.`
export const reportNewsPay = ({ amounts }: { readonly amounts: string | number }): string => `Pago: ${String(amounts)}`
export const reportNewsRefund = ({ amounts }: { readonly amounts: string | number }): string => `Recuperaste: ${String(amounts)}`
export const reportNewsSkillEarned = ({ percent, resource }: { readonly percent: string | number; readonly resource: string | number }): string => `Ganaste una habilidad de ${String(resource)}: +${String(percent)} % de ${String(resource)}.`
export const reportNewsTitle = (): string => `Noticias del pueblo`
export const reportNoReviewsDue = (): string => `No tienes repasos pendientes ahora.`
export const reportReviewsDue = ({ count }: { readonly count: string | number }): string => `Repasos pendientes: ${String(count)}`
export const reportStartReviews = (): string => `Empezar los repasos`
export const reviewAnswerField = (): string => `Tu respuesta en inglés`
export const reviewAskHint = (): string => `Pedir una pista`
export const reviewBackToTown = (): string => `Volver a tu pueblo`
export const reviewCheck = (): string => `Comprobar`
export const reviewCheckEmpty = (): string => `Escribe tu respuesta para comprobarla.`
export const reviewCheckNoChoice = (): string => `Elige un significado para comprobar tu respuesta.`
export const reviewChecking = (): string => `Comprobando…`
export const reviewComesBack = (): string => `Esta palabra volverá en unos minutos.`
export const reviewCorrect = (): string => `Correcto.`
export const reviewDueCount = ({ count }: { readonly count: string | number }): string => `Por repasar: ${String(count)}`
export const reviewFailed = (): string => `No hemos podido leer tu repaso.`
export const reviewHint = ({ firstLetter, letterCount }: { readonly firstLetter: string | number; readonly letterCount: number }): string => `Empieza por «${String(firstLetter)}» y tiene ${letterCount === 1 ? `${String(letterCount)} letra` : `${String(letterCount)} letras`}.`
export const reviewLessonReady = ({ number }: { readonly number: string | number }): string => `La lección ${String(number)} está lista`
export const reviewLevelOpen = ({ level }: { readonly level: string | number }): string => `Ya tienes las palabras para el nivel ${String(level)}.`
export const reviewLoading = (): string => `Estamos leyendo tu repaso…`
export const reviewNearMiss = (): string => `Casi. Revisa cómo se escribe y vuelve a comprobar.`
export const reviewNext = (): string => `Siguiente`
export const reviewNextReview = (): string => `Siguiente repaso:`
export const reviewNoCards = (): string => `Aún no tienes palabras que repasar.`
export const reviewNothingDue = (): string => `No tienes nada que repasar ahora.`
export const reviewRecallPrompt = (): string => `¿Cómo se dice en inglés?`
export const reviewRecognitionPrompt = (): string => `¿Qué significa?`
export const reviewRetry = (): string => `Volver a intentarlo`
export const reviewRightAnswer = (): string => `La correcta:`
export const reviewSkillEarned = ({ level, resource }: { readonly level: string | number; readonly resource: string | number }): string => `Habilidad ganada: ${String(resource)}, nivel ${String(level)}.`
export const reviewSkillRate = ({ percent, resource }: { readonly percent: string | number; readonly resource: string | number }): string => `+${String(percent)} % de ${String(resource)} / h.`
export const reviewSkillRates = ({ after, before, resource }: { readonly after: string | number; readonly before: string | number; readonly resource: string | number }): string => `${String(resource)}: +${String(before)} / h, ahora +${String(after)} / h`
export const reviewSkillWords = (): string => `Palabras:`
export const reviewTitle = (): string => `Repaso`
export const reviewWrong = (): string => `No es correcto.`
export const reviewYourAnswer = (): string => `Tu respuesta:`
export const scaffoldEs = (): string => `Español: una traducción junto a cada palabra nueva`
export const scaffoldLabel = (): string => `Idioma de ayuda`
export const scaffoldNone = (): string => `Ninguno: todo en inglés, con definiciones en inglés`
export const schoolBandLine = ({ band, count, total }: { readonly band: string | number; readonly count: string | number; readonly total: string | number }): string => `Banda ${String(band)}: ${String(count)} de ${String(total)} palabras estudiadas`
export const schoolGoToLessons = (): string => `Ir a tus lecciones`
export const schoolHoldoutCheckOpen = (): string => `Abrir la prueba`
export const schoolHoldoutCheckRow = ({ band, week }: { readonly band: string | number; readonly week: string | number }): string => `Tienes pendiente una prueba de palabras de la banda ${String(band)}, semana ${String(week)}.`
export const schoolHoldoutNote = (): string => `1 de cada 10 palabras se aparta para dos pruebas posteriores y vuelve después de la última.`
export const schoolLearning = ({ cap, inLearning }: { readonly cap: string | number; readonly inLearning: string | number }): string => `Palabras en aprendizaje: ${String(inLearning)} de ${String(cap)}`
export const schoolLearningFull = ({ count, wordCount }: { readonly count: number; readonly wordCount: string | number }): string => `${count === 1 ? `La siguiente lección trae ${String(wordCount)} palabra.` : `La siguiente lección trae ${String(wordCount)} palabras.`} Empieza los repasos.`
export const schoolLearningFullNextWordDue = ({ count, timeLeft, wordCount }: { readonly count: number; readonly timeLeft: string | number; readonly wordCount: string | number }): string => `${count === 1 ? `La siguiente lección trae ${String(wordCount)} palabra.` : `La siguiente lección trae ${String(wordCount)} palabras.`} La siguiente palabra en aprendizaje se repasa en ${String(timeLeft)}.`
export const schoolLessonCapReached = ({ cap, count, inLearning }: { readonly cap: string | number; readonly count: string | number; readonly inLearning: string | number }): string => `Palabras en aprendizaje: ${String(inLearning)} de ${String(cap)}. Esta lección trae ${String(count)}.`
export const schoolLessonNeedsSchool = ({ level }: { readonly level: string | number }): string => `Necesita la escuela en nivel ${String(level)}`
export const schoolLessonNext = (): string => `Siguiente lección`
export const schoolLessonNothingToRead = (): string => `Ahora no hay palabras para leer.`
export const schoolLessonReadWords = (): string => `Leer las palabras`
export const schoolLessonReward = ({ percent, resource }: { readonly percent: string | number; readonly resource: string | number }): string => `Habilidad: ${String(resource)} +${String(percent)} %`
export const schoolLessonSlotBusy = ({ number, timeLeft }: { readonly number: string | number; readonly timeLeft: string | number }): string => `La escuela está estudiando la lección ${String(number)}. Queda libre en ${String(timeLeft)}.`
export const schoolLessonStudied = (): string => `Estudiada`
export const schoolLessonStudy = ({ number }: { readonly number: string | number }): string => `Estudiar la lección ${String(number)}`
export const schoolLessonStudying = (): string => `En estudio`
export const schoolLessonTitle = ({ number }: { readonly number: string | number }): string => `Lección ${String(number)}`
export const schoolLessonWordListen = (): string => `Escuchar`
export const schoolLessonWordListenBlocked = (): string => `Tu navegador no tiene una voz de inglés de Estados Unidos que funcione sin conexión.`
export const schoolLessonWordNext = (): string => `Siguiente palabra`
export const schoolLessonWordPosition = ({ count, number }: { readonly count: string | number; readonly number: string | number }): string => `Palabra ${String(number)} de ${String(count)}`
export const schoolLessonWordRecord = (): string => `Grabar`
export const schoolLessonWordRecordDenied = (): string => `Para grabar hace falta el micrófono. Permítelo en los ajustes de tu navegador para este sitio y recarga la página.`
export const schoolLessonWordRecordStop = (): string => `Detener`
export const schoolLessonWordRecordUnreachable = (): string => `Townword no puede usar un micrófono ahora mismo.`
export const schoolLessonWordTakePlay = (): string => `Escuchar la tuya`
export const schoolLessonWordThen = (): string => `Cuando termine la lección, empiezan los repasos.`
export const schoolLessonWords = ({ count }: { readonly count: number }): string => `${count === 1 ? `1 palabra` : `${String(count)} palabras`}`
export const schoolLessons = (): string => `Lecciones`
export const schoolPathCount = ({ count, total }: { readonly count: string | number; readonly total: string | number }): string => `${String(count)} de ${String(total)}`
export const schoolPathLearned = (): string => `Aprendidas`
export const schoolPathRead = (): string => `Puedes leer`
export const schoolPathReviewed = (): string => `Puedes nombrar`
export const schoolPathStudied = (): string => `Estudiadas`
export const schoolReleasedSlotBusy = ({ band, number, timeLeft }: { readonly band: string | number; readonly number: string | number; readonly timeLeft: string | number }): string => `La escuela está estudiando las palabras que vuelven de la banda ${String(band)}, grupo ${String(number)}. Queda libre en ${String(timeLeft)}.`
export const schoolReleasedStopOf = ({ band, number }: { readonly band: string | number; readonly number: string | number }): string => `Parar el estudio de las palabras que vuelven de la banda ${String(band)}, grupo ${String(number)}`
export const schoolReleasedStudy = (): string => `Estudiar las palabras que vuelven`
export const schoolReleasedTitle = ({ band, number }: { readonly band: string | number; readonly number: string | number }): string => `Palabras que vuelven: banda ${String(band)}, grupo ${String(number)}`
export const schoolSkillName = ({ level, resource }: { readonly level: string | number; readonly resource: string | number }): string => `Habilidad de ${String(resource)}, nivel ${String(level)}`
export const schoolSkillRate = ({ percent, resource }: { readonly percent: string | number; readonly resource: string | number }): string => `+${String(percent)} % de ${String(resource)}`
export const schoolSkills = (): string => `Tus habilidades`
export const schoolSkillsNone = (): string => `Aún no tienes habilidades.`
export const schoolSlotDone = (): string => `La lección está lista. Estamos leyendo tu pueblo otra vez…`
export const schoolSlotRefund = (): string => `Si lo paras, la lección queda por estudiar y puedes volver a empezarla.`
export const schoolSlotStop = (): string => `Parar el estudio`
export const schoolSlotStopOf = ({ number }: { readonly number: string | number }): string => `Parar el estudio de la lección ${String(number)}`
export const schoolSlotTitle = (): string => `En estudio`
export const schoolTexts = (): string => `Para leer`
export const settingsCardsKept = (): string => `Tus palabras y tu progreso no cambian.`
export const settingsSaved = (): string => `Guardado.`
export const settingsSaving = (): string => `Guardando…`
export const settingsThemeDark = (): string => `Oscuro`
export const settingsThemeLight = (): string => `Claro`
export const settingsThemeSystem = (): string => `Sistema`
export const settingsThemeTitle = (): string => `Tema`
export const settingsTitle = (): string => `Ajustes`
export const shellLessonFinishLine = ({ number }: { readonly number: string | number }): string => `La lección ${String(number)} terminó.`
export const shellLessonFinishReleased = ({ band, number }: { readonly band: string | number; readonly number: string | number }): string => `Las palabras que vuelven de la banda ${String(band)}, grupo ${String(number)} terminaron.`
export const shellNavigationLearn = (): string => `Aprender`
export const shellNavigationMe = (): string => `Yo`
export const shellNavigationToday = (): string => `Hoy`
export const shellNavigationTown = (): string => `Pueblo`
export const shellRetainedWords = ({ count, total }: { readonly count: string | number; readonly total: number }): string => `${String(count)} de ${total === 1 ? `1 palabra aprendida` : `${String(total)} palabras aprendidas`}`
export const shellSending = (): string => `Enviando…`
export const shellSignOut = (): string => `Salir`
export const shellTitle = (): string => `Townword`
export const statusTomorrow = ({ time }: { readonly time: string | number }): string => `mañana ${String(time)}`
export const timeToday = ({ time }: { readonly time: string | number }): string => `Hoy, ${String(time)}`
export const todayBuildFor = ({ cost }: { readonly cost: string | number }): string => `Construir por ${String(cost)}`
export const todayCanDoNow = (): string => `Puedes hacer ahora`
export const todayGained = (): string => `Lo que ganó tu pueblo`
export const todayHiringReadyIn = ({ count, delivered, hires }: { readonly count: string | number; readonly delivered: string | number; readonly hires: string | number }): string => `${String(hires)}, ${String(delivered)} de ${String(count)} contratados, listos en`
export const todayInProgress = (): string => `En curso`
export const todayJobComingBack = (): string => `Tu equipo está volviendo, llega en`
export const todayJobOnTheWay = (): string => `Tu equipo va en camino, llega en`
export const todayJobWorking = (): string => `Tu equipo está trabajando, termina en`
export const todayKeepGoing = (): string => `Lee más`
export const todayLocked = (): string => `Bloqueado`
export const todayNextLevel = ({ level, place }: { readonly level: string | number; readonly place: string | number }): string => `${String(place)}, nivel ${String(level)}`
export const todaySentenceSay = (): string => `Dilo`
export const todayStartHere = (): string => `Empieza aquí`
export const todayWhileYouWait = (): string => `Mientras esperas`
export const todayWorkReadyIn = ({ level, place }: { readonly level: string | number; readonly place: string | number }): string => `${String(place)}, nivel ${String(level)}, termina en`
export const townAmount = ({ amount, resource }: { readonly amount: string | number; readonly resource: string | number }): string => `${String(amount)} de ${String(resource)}`
export const townBuild = ({ level }: { readonly level: string | number }): string => `Construir nivel ${String(level)}`
export const townCardReady = ({ level }: { readonly level: string | number }): string => `Puedes construir el nivel ${String(level)}.`
export const townCostName = ({ resource }: { readonly resource: string | number }): string => `de ${String(resource)}`
export const townFull = ({ capacity }: { readonly capacity: string | number }): string => `Lleno: ${String(capacity)}`
export const townFullAt = ({ clock }: { readonly clock: string | number }): string => `Lleno ${String(clock)}`
export const townGoalClose = (): string => `Cerrar la meta`
export const townGoalLine = ({ count, level, place, position }: { readonly count: string | number; readonly level: string | number; readonly place: string | number; readonly position: string | number }): string => `Meta ${String(position)} de ${String(count)}: ${String(place)}, nivel ${String(level)}`
export const townGoalPeople = ({ count }: { readonly count: string | number }): string => `Gente libre necesaria: ${String(count)}.`
export const townGoalReady = (): string => `Tienes lo que hace falta.`
export const townInWork = (): string => `En construcción`
export const townLabelCity = (): string => `Ciudad`
export const townLabelTown = (): string => `Pueblo`
export const townLevel = ({ level }: { readonly level: string | number }): string => `Nivel ${String(level)}`
export const townLoading = (): string => `Estamos leyendo tu pueblo…`
export const townNamingField = (): string => `Nombre del pueblo`
export const townNamingGoToTown = (): string => `Ir a tu pueblo`
export const townNamingMayor = (): string => `Ahora diriges tu propio pueblo.`
export const townNamingSubmit = (): string => `Empezar`
export const townNamingTitle = (): string => `Ponle nombre a tu pueblo`
export const townNextHoldoutCheck = ({ band }: { readonly band: string | number }): string => `Prueba de palabras de la banda ${String(band)}`
export const townNextLessonReadyIn = ({ number }: { readonly number: string | number }): string => `Lección ${String(number)} lista en`
export const townNextReleasedLesson = ({ band, number }: { readonly band: string | number; readonly number: string | number }): string => `Palabras que vuelven: banda ${String(band)}, grupo ${String(number)}`
export const townNextReleasedReadyIn = ({ band, number }: { readonly band: string | number; readonly number: string | number }): string => `Palabras que vuelven: banda ${String(band)}, grupo ${String(number)} listas en`
export const townNextTitle = (): string => `Tu siguiente paso`
export const townNotBuilt = (): string => `Sin construir`
export const townOfficeBusy = (): string => `Espera a que termine esta contratación.`
export const townOfficeCountTruck = (): string => `Camiones a contratar`
export const townOfficeCountWorker = (): string => `Trabajadores a contratar`
export const townOfficeCountNeeded = (): string => `Contrata 1 o más.`
export const townOfficeDelivered = ({ count, delivered }: { readonly count: string | number; readonly delivered: string | number }): string => `${String(delivered)} de ${String(count)} contratados`
export const townOfficeDone = (): string => `La contratación terminó. Estamos leyendo tu pueblo otra vez…`
export const townOfficeHireTruck = ({ count }: { readonly count: number }): string => `${count === 1 ? `Contratar 1 camión` : `Contratar ${String(count)} camiones`}`
export const townOfficeHireWorker = ({ count }: { readonly count: number }): string => `${count === 1 ? `Contratar 1 trabajador` : `Contratar ${String(count)} trabajadores`}`
export const townOfficeHireAnyTruck = (): string => `Contratar camiones`
export const townOfficeHireAnyWorker = (): string => `Contratar trabajadores`
export const townOfficeHiring = (): string => `Contratación`
export const townOfficeIdle = (): string => `Ahora no hay ninguna contratación.`
export const townOfficeNeedsLevel = ({ level }: { readonly level: string | number }): string => `Necesita la oficina en nivel ${String(level)}`
export const townOfficePeopleName = ({ count }: { readonly count: number }): string => `${count === 1 ? `persona` : `personas`}`
export const townOfficeRefund = (): string => `Si la paras, recuperas el costo de las contrataciones que no llegaron.`
export const townOfficeStop = (): string => `Parar la contratación`
export const townOfficeStopOfTruck = (): string => `Parar la contratación de camiones`
export const townOfficeStopOfWorker = (): string => `Parar la contratación de trabajadores`
export const townOfficeTeamTruck = ({ count }: { readonly count: number }): string => `Tu equipo: ${count === 1 ? `1 camión` : `${String(count)} camiones`}`
export const townOfficeTeamWorker = ({ count }: { readonly count: number }): string => `Tu equipo: ${count === 1 ? `1 trabajador` : `${String(count)} trabajadores`}`
export const townPeople = ({ atWork, free }: { readonly atWork: string | number; readonly free: number }): string => `Gente: ${free === 1 ? `1 libre` : `${String(free)} libres`}, ${String(atWork)} trabajando`
export const townPeopleAtWork = ({ people }: { readonly people: string | number }): string => `Gente trabajando: +${String(people)}`
export const townPeopleShort = ({ free, needed }: { readonly free: number; readonly needed: string | number }): string => `Gente necesaria: ${String(needed)}. ${free === 1 ? `Libre: 1` : `Libres: ${String(free)}`}.`
export const townRate = ({ rate }: { readonly rate: string | number }): string => `+${String(rate)} / h`
export const townReadyAt = ({ time }: { readonly time: string | number }): string => `Lista ${String(time)}`
export const townReadyIn = ({ time }: { readonly time: string | number }): string => `Lista en ${String(time)}`
export const townSeasonDays = ({ days }: { readonly days: number }): string => `${days === 1 ? `${String(days)} día` : `${String(days)} días`}`
export const townSeasonEndsIn = ({ season, timeLeft }: { readonly season: string | number; readonly timeLeft: string | number }): string => `${String(season)} termina en ${String(timeLeft)}`
export const townSeasonLine = ({ season, year }: { readonly season: string | number; readonly year: string | number }): string => `${String(season)}, año ${String(year)}`
export const townShortMark = (): string => `, falta`
export const townShortfall = ({ missing }: { readonly missing: string | number }): string => `Necesitas ${String(missing)} más.`
export const townStockOf = ({ capacity }: { readonly capacity: string | number }): string => `de ${String(capacity)}`
export const townStocks = (): string => `En el almacén`
export const townTipClose = (): string => `Cerrar el consejo`
export const townTipFullStore = (): string => `Cuando el dinero, la comida, la energía o el material están llenos, tu pueblo no gana más. Construye el almacén para guardar más.`
export const townTipJobs = (): string => `Tus trabajadores y camiones están libres. Envía un equipo a un trabajo en el mapa a cambio de un pago.`
export const townTipOffice = (): string => `En la oficina puedes contratar trabajadores y camiones. Envíalos a trabajos en el mapa.`
export const townTipPeople = (): string => `Las obras necesitan gente libre. Construye los hogares para tener más gente.`
export const townTipSeasons = (): string => `En primavera, verano, otoño e invierno, tu pueblo puede ganar más o menos.`
export const townTipTitle = (): string => `Consejo`
export const townTipWaitingList = (): string => `Mientras haya una obra en marcha, otras obras pueden esperar en la lista de espera. Empiezan cuando esa obra esté lista.`
export const townTopLevel = (): string => `Nivel máximo`
export const townTryAgain = (): string => `Volver a intentarlo`
export const townWordsLearned = ({ count }: { readonly count: string | number }): string => `Palabras aprendidas: ${String(count)}`
export const townWordsNeeded = ({ held, needed, standing }: { readonly held: string | number; readonly needed: string | number; readonly standing: 'stable' | 'retained' }): string => `${standing === 'stable' ? `Necesita ${String(needed)} palabras fuera de aprendizaje: ${String(held)} de ${String(needed)}` : standing === 'retained' ? `Necesita ${String(needed)} palabras aprendidas: ${String(held)} de ${String(needed)}` : `Necesita ${String(needed)} palabras aprendidas: ${String(held)} de ${String(needed)}`}`
export const townWordsReviewed = ({ count }: { readonly count: string | number }): string => `Palabras fuera de aprendizaje: ${String(count)}`
export const townWorkDone = (): string => `La obra está lista. Estamos leyendo tu pueblo otra vez…`
export const townWorkReady = (): string => `Lista`
export const townWorkRefund = (): string => `Si la paras, recuperas todo lo que costó, y lo mismo por cada obra en espera que dependa de ella.`
export const townWorkStop = (): string => `Parar la obra`
export const townWorkStopOf = ({ level, place }: { readonly level: string | number; readonly place: string | number }): string => `Parar la obra: ${String(place)}, nivel ${String(level)}`
export const townWorkTitle = (): string => `Obra`
export const townWorkWaitingList = (): string => `Lista de espera`
export const verificationBannerLine = (): string => `Confirma tu correo`
export const verificationBannerResend = (): string => `Reenviar`
export const verificationBannerSent = (): string => `Enviado. Revisa tu correo.`
export const verificationVerifyTitle = (): string => `Confirma tu correo`
export const verificationVerifyToTown = (): string => `Ir a tu pueblo`
export const verificationVerifyVerified = (): string => `Tu correo queda confirmado.`
export const verificationVerifyVerifying = (): string => `Estamos confirmando tu correo…`
