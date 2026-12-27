export const locale = 'en'
export const authEmail = (): string => `Email`
export const authLanguageEn = (): string => `English`
export const authLanguageEs = (): string => `Español`
export const authPassword = (): string => `Password`
export const authSending = (): string => `Sending`
export const authSignInForgotPassword = (): string => `Forgot your password?`
export const authSignInSubmit = (): string => `Sign in`
export const authSignInSwitchLink = (): string => `Create your account`
export const authSignInSwitchPrompt = (): string => `No account yet?`
export const authSignInTitle = (): string => `Sign in`
export const authSignUpPasswordHint = (): string => `At least 8 characters.`
export const authSignUpScaffoldChange = (): string => `You can change it at any time in Settings.`
export const authSignUpSubmit = (): string => `Create account`
export const authSignUpSwitchLink = (): string => `Sign in`
export const authSignUpSwitchPrompt = (): string => `Already have an account?`
export const authSignUpTitle = (): string => `Create your account`
export const authTagline = (): string => `Learn the English you use every day.`
export const lessonsBandLine = ({ band, count, total }: { readonly band: string | number; readonly count: string | number; readonly total: string | number }): string => `Band ${String(band)}: ${String(count)} of ${String(total)} words studied`
export const lessonsGoToLessons = (): string => `Go to your lessons`
export const lessonsLessonNext = (): string => `Next lesson`
export const lessonsLessonNothingToRead = (): string => `No words to read now.`
export const lessonsLessonReadWords = (): string => `Read the words`
export const lessonsLessonStudied = (): string => `Studied`
export const lessonsLessonStudy = ({ number }: { readonly number: string | number }): string => `Study lesson ${String(number)}`
export const lessonsLessonTitle = ({ number }: { readonly number: string | number }): string => `Lesson ${String(number)}`
export const lessonsLessonWordListen = (): string => `Listen`
export const lessonsLessonWordListenBlocked = (): string => `Your browser has no US English voice that works offline.`
export const lessonsLessonWordNext = (): string => `Next word`
export const lessonsLessonWordPosition = ({ count, number }: { readonly count: string | number; readonly number: string | number }): string => `Word ${String(number)} of ${String(count)}`
export const lessonsLessonWordRecord = (): string => `Record`
export const lessonsLessonWordRecordDenied = (): string => `Recording needs your microphone. Allow it in your browser's settings for this site, then reload the page.`
export const lessonsLessonWordRecordStop = (): string => `Stop`
export const lessonsLessonWordRecordUnreachable = (): string => `Townword can't reach a microphone right now.`
export const lessonsLessonWordTakePlay = (): string => `Play yours`
export const lessonsLessonWords = ({ count }: { readonly count: number }): string => `${count === 1 ? `1 word` : `${String(count)} words`}`
export const lessonsLessons = (): string => `Lessons`
export const lessonsLoading = (): string => `Reading your lessons…`
export const lessonsPathCount = ({ count, total }: { readonly count: string | number; readonly total: string | number }): string => `${String(count)} of ${String(total)}`
export const lessonsPathLearned = (): string => `Learned`
export const lessonsPathRead = (): string => `Can read`
export const lessonsPathReviewed = (): string => `Can name`
export const lessonsPathStudied = (): string => `Studied`
export const lessonsTexts = (): string => `Read`
export const lessonsTryAgain = (): string => `Try again`
export const mailResetSubject = (): string => `Change your password`
export const mailResetText = ({ link }: { readonly link: string | number }): string => `Someone asked to change your Townword password. If it was you, open this link and choose a new one:\n\n${String(link)}\n\nThe link works for one hour and only once.\n\nIf you did not ask for this, ignore this email: your password stays the same.`
export const mailVerificationSubject = (): string => `Confirm your email`
export const mailVerificationText = ({ link }: { readonly link: string | number }): string => `Open this link to confirm this email for your Townword account:\n\n${String(link)}\n\nThe link works for 24 hours and only once. If it expires, ask for another one from the app.\n\nIf you did not create an account, ignore this email.`
export const passwordResetNewPasswordChanged = (): string => `Your password has changed and we have closed all your sessions.`
export const passwordResetNewPasswordNewLink = (): string => `Ask for another link`
export const passwordResetNewPasswordPassword = (): string => `New password`
export const passwordResetNewPasswordPasswordHint = (): string => `At least 8 characters.`
export const passwordResetNewPasswordSubmit = (): string => `Change password`
export const passwordResetNewPasswordTitle = (): string => `Choose a new password`
export const passwordResetRequestConfirmation = (): string => `If that email has a confirmed account, a link that works for one hour is on its way.`
export const passwordResetRequestSubmit = (): string => `Send link`
export const passwordResetRequestTitle = (): string => `Reset your password`
export const placementBand = ({ band }: { readonly band: string | number }): string => `Band ${String(band)}`
export const placementChoose = (): string => `Choose a meaning to go on.`
export const placementClosedNone = (): string => `You have no placement to take. Your lessons wait in Learn.`
export const placementFailed = (): string => `We couldn't read your placement.`
export const placementLoading = (): string => `Reading your placement…`
export const placementNext = (): string => `Next`
export const placementNotPlacedOut = (): string => `Not placed out.`
export const placementOfferLine = (): string => `Know some English already? A short check lets you start further on.`
export const placementOfferLink = (): string => `Take the placement`
export const placementOfferResumeLink = (): string => `Go on with the placement`
export const placementOfferedLine = (): string => `You see English words one at a time and choose what each one means. Know almost every word of a band, and its lessons count as known: you skip them. You can take it only once.`
export const placementOfferedSkipLine = (): string => `Skip it, and you start at lesson 1.`
export const placementPlacedOut = (): string => `Placed out: its lessons count as known.`
export const placementProgress = ({ number, total }: { readonly number: string | number; readonly total: string | number }): string => `Word ${String(number)} of ${String(total)}`
export const placementPrompt = (): string => `What does it mean?`
export const placementResultBand = ({ band, score }: { readonly band: string | number; readonly score: number }): string => `Band ${String(band)}: ${score === 1 ? `1 right` : `${String(score)} right`}`
export const placementResultTitle = (): string => `Your result`
export const placementRetry = (): string => `Try again`
export const placementSendBand = ({ band }: { readonly band: string | number }): string => `Send band ${String(band)}`
export const placementSending = (): string => `Sending…`
export const placementSkip = (): string => `Skip the placement`
export const placementStart = (): string => `Start the placement`
export const placementTitle = (): string => `Placement`
export const placementWaitForOther = (): string => `Wait until your other choice is sent.`
export const refusalCallBudgetSpent = ({ time }: { readonly time: string | number }): string => `No more calls for now. The next one opens ${String(time)}.`
export const refusalCallOver = (): string => `This call is over.`
export const refusalCallUnavailable = (): string => `The line broke up. What you said is still here.`
export const refusalEmailTaken = (): string => `There is already an account with that email. Sign in with it or use another email.`
export const refusalFeedbackBudgetSpent = (): string => `You have used today's sentence checks. Try again later.`
export const refusalFrameNotShown = (): string => `This sentence was not ready to compare. Go back to your reviews to see it again.`
export const refusalHintOnRecognition = (): string => `You choose this word from a list, so it has no hint. The hint comes when you have to write it.`
export const refusalInvalidCredentials = (): string => `The email or the password is not correct.`
export const refusalLessonAlreadyStudied = (): string => `You already studied that lesson: its words are in your reviews.`
export const refusalMailNotSent = (): string => `We could not send it.`
export const refusalMalformedEmail = (): string => `Enter a valid email, like name@example.com.`
export const refusalNoSentenceToGrade = (): string => `There is no sentence to compare on this card. Go back to your reviews to see it again.`
export const refusalNotEnoughCallPhrases = (): string => `Dana needs three phrases you've already studied. Keep going with your lessons.`
export const refusalOwnSentenceRefused = ({ fault }: { readonly fault: 'blank' | 'tooLong' | 'noLetter' | 'notLatin' }): string => `${fault === 'blank' ? `Write a sentence first.` : fault === 'tooLong' ? `Write 200 characters or fewer.` : fault === 'noLetter' ? `Write your sentence with words.` : fault === 'notLatin' ? `Write your sentence with English letters.` : `Write your sentence with English letters.`}`
export const refusalReplyRefused = (): string => `Dana can't read that. Write it in English, in 300 characters or fewer.`
export const refusalReviewNotDue = (): string => `That word is not due yet. Go back to your reviews to see the ones that are.`
export const refusalSentenceAwaitingGrade = (): string => `You already wrote this sentence. Go back to your reviews to say if you had the word.`
export const refusalSentenceFeedbackUnavailable = (): string => `The check is not available now. Your sentence was not checked. Try again later.`
export const refusalTokenInvalid = (): string => `That link does not work: it has expired, it was already used or it was never sent. Ask for another one.`
export const refusalUnexpected = (): string => `We could not reach the server. Try again in a moment.`
export const refusalUnknownCall = (): string => `This call isn't here anymore.`
export const refusalUnknownChoice = (): string => `That choice is no longer on the card. Go back to your reviews to see it again.`
export const refusalUnknownWord = (): string => `That word is not in your lessons. Go back to your reviews.`
export const refusalWeakPassword = (): string => `Your password needs at least 8 characters.`
export const refusalWordNotHeld = (): string => `That word is not in your lessons. Go back to your reviews.`
export const reviewAnswerField = (): string => `Your answer in English`
export const reviewAskHint = (): string => `Ask for a hint`
export const reviewBackToToday = (): string => `Back to Today`
export const reviewCheck = (): string => `Check`
export const reviewCheckEmpty = (): string => `Enter your answer to check it.`
export const reviewCheckNoChoice = (): string => `Choose a meaning to check your answer.`
export const reviewChecking = (): string => `Checking…`
export const reviewComesBack = (): string => `This word will come back in a few minutes.`
export const reviewCorrect = (): string => `Correct.`
export const reviewDue = ({ count }: { readonly count: string | number }): string => `Reviews due: ${String(count)}`
export const reviewDueCount = ({ count }: { readonly count: string | number }): string => `Reviews due: ${String(count)}`
export const reviewFailed = (): string => `We could not read your reviews.`
export const reviewHint = ({ firstLetter, letterCount }: { readonly firstLetter: string | number; readonly letterCount: number }): string => `It starts with “${String(firstLetter)}” and has ${letterCount === 1 ? `${String(letterCount)} letter` : `${String(letterCount)} letters`}.`
export const reviewLessonReady = ({ number }: { readonly number: string | number }): string => `Lesson ${String(number)} is ready`
export const reviewLessonRetained = ({ number }: { readonly number: string | number }): string => `You know every word of lesson ${String(number)} now:`
export const reviewLoading = (): string => `Reading your reviews…`
export const reviewNearMiss = (): string => `Almost. Check the spelling and try again.`
export const reviewNext = (): string => `Next`
export const reviewNextReview = (): string => `Next review:`
export const reviewNoCards = (): string => `You have no words to review.`
export const reviewNoneDue = (): string => `No reviews due now.`
export const reviewNothingDue = (): string => `No reviews due now.`
export const reviewRecallPrompt = (): string => `How do you say it in English?`
export const reviewRecognitionPrompt = (): string => `What does it mean?`
export const reviewRetry = (): string => `Try again`
export const reviewRightAnswer = (): string => `The right answer:`
export const reviewSentencesOnPhone = (): string => `The reviews left ask you to write a whole sentence. Do them in the app on your phone.`
export const reviewStart = (): string => `Start the reviews`
export const reviewThisLessonRetained = (): string => `You know every word of this lesson now:`
export const reviewTitle = (): string => `Reviews`
export const reviewWrong = (): string => `That is not correct.`
export const reviewYourAnswer = (): string => `Your answer:`
export const scaffoldEs = (): string => `Spanish: a translation beside each new word`
export const scaffoldLabel = (): string => `Help language`
export const scaffoldNone = (): string => `None: everything in English, with English definitions`
export const settingsCardsKept = (): string => `Your words and progress stay as they are.`
export const settingsLoading = (): string => `Reading your settings…`
export const settingsSaved = (): string => `Saved.`
export const settingsSaving = (): string => `Saving…`
export const settingsThemeDark = (): string => `Dark`
export const settingsThemeLight = (): string => `Light`
export const settingsThemeSystem = (): string => `System`
export const settingsThemeTitle = (): string => `Theme`
export const settingsTitle = (): string => `Settings`
export const shellNavigationLearn = (): string => `Learn`
export const shellNavigationMe = (): string => `Me`
export const shellNavigationToday = (): string => `Today`
export const shellRetainedWords = ({ count, total }: { readonly count: string | number; readonly total: number }): string => `${String(count)} of ${total === 1 ? `1 word` : `${String(total)} words`} learned`
export const shellSending = (): string => `Sending…`
export const shellSignOut = (): string => `Sign out`
export const shellTitle = (): string => `Townword`
export const statusTomorrow = ({ time }: { readonly time: string | number }): string => `tomorrow ${String(time)}`
export const todayCanDoNow = (): string => `You can do now`
export const todayFailed = (): string => `We could not read your lessons.`
export const todayKeepGoing = (): string => `Read more`
export const todayNextTitle = (): string => `What is next`
export const todaySentenceSay = (): string => `Say it`
export const todayStartHere = (): string => `Start here`
export const verificationBannerLine = (): string => `Confirm your email`
export const verificationBannerResend = (): string => `Send again`
export const verificationBannerSent = (): string => `Sent. Check your email.`
export const verificationVerifyTitle = (): string => `Confirm your email`
export const verificationVerifyToToday = (): string => `Go to Today`
export const verificationVerifyVerified = (): string => `Your email is confirmed.`
export const verificationVerifyVerifying = (): string => `Confirming your email…`
