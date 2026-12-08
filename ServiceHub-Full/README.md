# ServiceHub (full project)

Customer + Provider app, Firebase Auth (Phone OTP) + Firestore se connected.

## Setup (10 min)
1. Firebase console me project banao, Android app add karo (package: `com.rajat.servicehub`).
2. `google-services.json` download karke `app/` folder me daalo (zaroori, nahi to build fail hoga).
3. Firebase me enable karo:
   - Authentication > Sign-in method > **Phone**
   - Firestore Database (test ya production mode)
4. Firestore > Rules me `firestore.rules` ka content paste karke Publish karo.
5. Phone auth ke liye: Project settings > Android app me apna **SHA-1 aur SHA-256** add karo
   (Android Studio: Gradle > app > Tasks > android > signingReport).
   Testing ke liye Authentication > Phone > "Phone numbers for testing" me fake number + OTP daal sakte ho.
6. Android Studio me project open karo, Gradle sync, Run.

## Pehli baar test karna
1. Phone A se login > role **Service provider** chuno (Config.AUTO_APPROVE_PROVIDERS = true hai, to seedha approved).
2. Customer role se login karo > Home par "Sample categories add karo" dabao.
3. Provider account me Services tab > + > service add karo (category chuno). Dashboard par Online karo.
4. Customer account: category > provider > Book > booking karo.
5. Provider Jobs tab me Accept > Raaste me > Kaam shuru > Complete. Customer review de sakta hai.

## Structure
- `data/Models.kt`, `data/Repo.kt`: models aur saare Firestore calls (koi composite index nahi chahiye)
- `SessionViewModel.kt`: OTP login, role, session
- `ui/customer/*`: Home, Category, Provider detail, Booking, My bookings, Detail + review, Profile
- `ui/provider/*`: Dashboard, Jobs, Services, Profile

## Abhi basic / baaki hai (production se pehle)
- Payment gateway (Razorpay) abhi nahi hai, sirf COD/UPI mode record hota hai
- Wallet aur rating update abhi app se hota hai. Production me Cloud Functions se karo
- KYC upload, admin panel, chat, push notifications (FCM), map/location search
- Rules me categories write dev ke liye open hai. Admin-only karo
