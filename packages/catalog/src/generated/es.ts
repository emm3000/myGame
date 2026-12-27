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
export const authSignInTitle = (): string => `Entra`
export const authSignUpPasswordHint = (): string => `Al menos 8 caracteres.`
export const authSignUpScaffoldChange = (): string => `Puedes cambiarlo cuando quieras en Ajustes.`
export const authSignUpSubmit = (): string => `Crear cuenta`
export const authSignUpSwitchLink = (): string => `Entra`
export const authSignUpSwitchPrompt = (): string => `¿Ya tienes cuenta?`
export const authSignUpTitle = (): string => `Crea tu cuenta`
export const authTagline = (): string => `Aprende el inglés que usas cada día.`
export const lessonsBandLine = ({ band, count, total }: { readonly band: string | number; readonly count: string | number; readonly total: string | number }): string => `Banda ${String(band)}: ${String(count)} de ${String(total)} palabras estudiadas`
export const lessonsGoToLessons = (): string => `Ir a tus lecciones`
export const lessonsLessonNext = (): string => `Siguiente lección`
export const lessonsLessonNothingToRead = (): string => `Ahora no hay palabras para leer.`
export const lessonsLessonReadWords = (): string => `Leer las palabras`
export const lessonsLessonStudied = (): string => `Estudiada`
export const lessonsLessonStudy = ({ number }: { readonly number: string | number }): string => `Estudiar la lección ${String(number)}`
export const lessonsLessonTitle = ({ number }: { readonly number: string | number }): string => `Lección ${String(number)}`
export const lessonsLessonWordListen = (): string => `Escuchar`
export const lessonsLessonWordListenBlocked = (): string => `Tu navegador no tiene una voz de inglés de Estados Unidos que funcione sin conexión.`
export const lessonsLessonWordNext = (): string => `Siguiente palabra`
export const lessonsLessonWordPosition = ({ count, number }: { readonly count: string | number; readonly number: string | number }): string => `Palabra ${String(number)} de ${String(count)}`
export const lessonsLessonWordRecord = (): string => `Grabar`
export const lessonsLessonWordRecordDenied = (): string => `Para grabar hace falta el micrófono. Permítelo en los ajustes de tu navegador para este sitio y recarga la página.`
export const lessonsLessonWordRecordStop = (): string => `Detener`
export const lessonsLessonWordRecordUnreachable = (): string => `Townword no puede usar un micrófono ahora mismo.`
export const lessonsLessonWordTakePlay = (): string => `Escuchar la tuya`
export const lessonsLessonWords = ({ count }: { readonly count: number }): string => `${count === 1 ? `1 palabra` : `${String(count)} palabras`}`
export const lessonsLessons = (): string => `Lecciones`
export const lessonsLoading = (): string => `Estamos leyendo tus lecciones…`
export const lessonsPathCount = ({ count, total }: { readonly count: string | number; readonly total: string | number }): string => `${String(count)} de ${String(total)}`
export const lessonsPathLearned = (): string => `Aprendidas`
export const lessonsPathRead = (): string => `Puedes leer`
export const lessonsPathReviewed = (): string => `Puedes nombrar`
export const lessonsPathStudied = (): string => `Estudiadas`
export const lessonsTexts = (): string => `Para leer`
export const lessonsTryAgain = (): string => `Volver a intentarlo`
export const mailResetSubject = (): string => `Cambia tu contraseña`
export const mailResetText = ({ link }: { readonly link: string | number }): string => `Alguien ha pedido cambiar tu contraseña de Townword. Si fuiste tú, abre este enlace y elige una nueva:\n\n${String(link)}\n\nEl enlace vale una hora y una sola vez.\n\nSi no pediste nada, ignora este correo: tu contraseña sigue siendo la misma.`
export const mailVerificationSubject = (): string => `Confirma tu correo`
export const mailVerificationText = ({ link }: { readonly link: string | number }): string => `Confirma que este correo es el de tu cuenta de Townword abriendo este enlace:\n\n${String(link)}\n\nEl enlace vale 24 horas y una sola vez. Si caduca, pide otro desde la aplicación.\n\nSi no has creado ninguna cuenta, ignora este correo.`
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
export const placementClosedNone = (): string => `No tienes ninguna prueba de nivel pendiente. Tus lecciones te esperan en Aprender.`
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
export const refusalCallBudgetSpent = ({ time }: { readonly time: string | number }): string => `No hay más llamadas por ahora. La próxima se abre ${String(time)}.`
export const refusalCallOver = (): string => `Esta llamada ya terminó.`
export const refusalCallUnavailable = (): string => `Se cortó la línea. Lo que dijiste sigue aquí.`
export const refusalEmailTaken = (): string => `Ya hay una cuenta con ese correo. Entra con ella o usa otro correo.`
export const refusalFeedbackBudgetSpent = (): string => `Ya usaste las revisiones de frases de hoy. Inténtalo más tarde.`
export const refusalFrameNotShown = (): string => `Esta frase aún no se podía comparar. Vuelve al repaso para verla de nuevo.`
export const refusalHintOnRecognition = (): string => `Esta palabra se elige entre opciones y no lleva pista. La pista llega cuando toca escribirla.`
export const refusalInvalidCredentials = (): string => `El correo o la contraseña no son correctos.`
export const refusalLessonAlreadyStudied = (): string => `Ya estudiaste esa lección: sus palabras están en tu repaso.`
export const refusalMailNotSent = (): string => `No hemos podido enviarlo.`
export const refusalMalformedEmail = (): string => `Escribe un correo válido, como nombre@ejemplo.com.`
export const refusalNoSentenceToGrade = (): string => `En esta tarjeta no hay ninguna frase que comparar. Vuelve al repaso para verla de nuevo.`
export const refusalNotEnoughCallPhrases = (): string => `Dana necesita tres frases que ya hayas estudiado. Sigue con tus lecciones.`
export const refusalOwnSentenceRefused = ({ fault }: { readonly fault: 'blank' | 'tooLong' | 'noLetter' | 'notLatin' }): string => `${fault === 'blank' ? `Escribe una frase primero.` : fault === 'tooLong' ? `Escribe 200 caracteres o menos.` : fault === 'noLetter' ? `Escribe tu frase con palabras.` : fault === 'notLatin' ? `Escribe tu frase con letras del inglés.` : `Escribe tu frase con letras del inglés.`}`
export const refusalReplyRefused = (): string => `Dana no puede leer eso. Escríbelo en inglés, en 300 caracteres o menos.`
export const refusalReviewNotDue = (): string => `Esa palabra aún no toca repasarla. Vuelve al repaso para ver las que sí.`
export const refusalSentenceAwaitingGrade = (): string => `Ya escribiste esta frase. Vuelve al repaso para decir si tenías la palabra.`
export const refusalSentenceFeedbackUnavailable = (): string => `La revisión no está disponible ahora. Tu frase no se revisó. Inténtalo más tarde.`
export const refusalTokenInvalid = (): string => `Ese enlace no vale: ha caducado, ya se ha usado o nunca se envió. Pide otro.`
export const refusalUnexpected = (): string => `No hemos podido hablar con el servidor. Vuelve a intentarlo en un momento.`
export const refusalUnknownCall = (): string => `Esta llamada ya no está.`
export const refusalUnknownChoice = (): string => `Esa opción ya no está en la tarjeta. Vuelve al repaso para verla de nuevo.`
export const refusalUnknownWord = (): string => `Esa palabra no está en tus lecciones. Vuelve al repaso.`
export const refusalWeakPassword = (): string => `Tu contraseña necesita al menos 8 caracteres.`
export const refusalWordNotHeld = (): string => `Esa palabra no está en tus lecciones. Vuelve al repaso.`
export const reviewAnswerField = (): string => `Tu respuesta en inglés`
export const reviewAskHint = (): string => `Pedir una pista`
export const reviewBackToToday = (): string => `Volver a Hoy`
export const reviewCheck = (): string => `Comprobar`
export const reviewCheckEmpty = (): string => `Escribe tu respuesta para comprobarla.`
export const reviewCheckNoChoice = (): string => `Elige un significado para comprobar tu respuesta.`
export const reviewChecking = (): string => `Comprobando…`
export const reviewComesBack = (): string => `Esta palabra volverá en unos minutos.`
export const reviewCorrect = (): string => `Correcto.`
export const reviewDue = ({ count }: { readonly count: string | number }): string => `Repasos pendientes: ${String(count)}`
export const reviewDueCount = ({ count }: { readonly count: string | number }): string => `Por repasar: ${String(count)}`
export const reviewFailed = (): string => `No hemos podido leer tu repaso.`
export const reviewHint = ({ firstLetter, letterCount }: { readonly firstLetter: string | number; readonly letterCount: number }): string => `Empieza por «${String(firstLetter)}» y tiene ${letterCount === 1 ? `${String(letterCount)} letra` : `${String(letterCount)} letras`}.`
export const reviewLessonReady = ({ number }: { readonly number: string | number }): string => `La lección ${String(number)} está lista`
export const reviewLessonRetained = ({ number }: { readonly number: string | number }): string => `Ya sabes todas las palabras de la lección ${String(number)}:`
export const reviewLoading = (): string => `Estamos leyendo tu repaso…`
export const reviewNearMiss = (): string => `Casi. Revisa cómo se escribe y vuelve a comprobar.`
export const reviewNext = (): string => `Siguiente`
export const reviewNextReview = (): string => `Siguiente repaso:`
export const reviewNoCards = (): string => `Aún no tienes palabras que repasar.`
export const reviewNoneDue = (): string => `No tienes repasos pendientes ahora.`
export const reviewNothingDue = (): string => `No tienes nada que repasar ahora.`
export const reviewRecallPrompt = (): string => `¿Cómo se dice en inglés?`
export const reviewRecognitionPrompt = (): string => `¿Qué significa?`
export const reviewRetry = (): string => `Volver a intentarlo`
export const reviewRightAnswer = (): string => `La correcta:`
export const reviewSentencesOnPhone = (): string => `En los repasos que quedan tienes que escribir una frase entera. Hazlos en la app de tu teléfono.`
export const reviewStart = (): string => `Empezar los repasos`
export const reviewThisLessonRetained = (): string => `Ya sabes todas las palabras de esta lección:`
export const reviewTitle = (): string => `Repaso`
export const reviewWrong = (): string => `No es correcto.`
export const reviewYourAnswer = (): string => `Tu respuesta:`
export const scaffoldEs = (): string => `Español: una traducción junto a cada palabra nueva`
export const scaffoldLabel = (): string => `Idioma de ayuda`
export const scaffoldNone = (): string => `Ninguno: todo en inglés, con definiciones en inglés`
export const settingsCardsKept = (): string => `Tus palabras y tu progreso no cambian.`
export const settingsLoading = (): string => `Estamos leyendo tus ajustes…`
export const settingsSaved = (): string => `Guardado.`
export const settingsSaving = (): string => `Guardando…`
export const settingsThemeDark = (): string => `Oscuro`
export const settingsThemeLight = (): string => `Claro`
export const settingsThemeSystem = (): string => `Sistema`
export const settingsThemeTitle = (): string => `Tema`
export const settingsTitle = (): string => `Ajustes`
export const shellNavigationLearn = (): string => `Aprender`
export const shellNavigationMe = (): string => `Yo`
export const shellNavigationToday = (): string => `Hoy`
export const shellRetainedWords = ({ count, total }: { readonly count: string | number; readonly total: number }): string => `${String(count)} de ${total === 1 ? `1 palabra aprendida` : `${String(total)} palabras aprendidas`}`
export const shellSending = (): string => `Enviando…`
export const shellSignOut = (): string => `Salir`
export const shellTitle = (): string => `Townword`
export const statusTomorrow = ({ time }: { readonly time: string | number }): string => `mañana ${String(time)}`
export const todayCanDoNow = (): string => `Puedes hacer ahora`
export const todayFailed = (): string => `No hemos podido leer tus lecciones.`
export const todayKeepGoing = (): string => `Lee más`
export const todayNextTitle = (): string => `Tu siguiente paso`
export const todaySentenceSay = (): string => `Dilo`
export const todayStartHere = (): string => `Empieza aquí`
export const verificationBannerLine = (): string => `Confirma tu correo`
export const verificationBannerResend = (): string => `Reenviar`
export const verificationBannerSent = (): string => `Enviado. Revisa tu correo.`
export const verificationVerifyTitle = (): string => `Confirma tu correo`
export const verificationVerifyToToday = (): string => `Ir a Hoy`
export const verificationVerifyVerified = (): string => `Tu correo queda confirmado.`
export const verificationVerifyVerifying = (): string => `Estamos confirmando tu correo…`
