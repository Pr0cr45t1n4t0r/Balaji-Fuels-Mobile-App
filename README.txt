LPG MANAGER - NATIVE ANDROID APP  (source project)
==================================================
Real Android screens (not a web page). The app has NO database of its own: every entry, quotation and report comes from /
goes to the LPG Manager program on your office computer, through its secure phone interface.

WHAT IT DOES
  - Sale entry and Purchase entry (also sales return / purchase return). Rates fill in by party and date.
  - Ledger & reports: customer / dealer ledger, outstanding, stock register, cylinder stock ledger -> open the PDF,
    share it (WhatsApp, Gmail ...) or have the office program e-mail it.
  - Rate quotation: the customer's current rate list as PDF / e-mail.
  - Quotations: make a new quotation (existing or new customer, items, qty, rate, GST, validity, note), save it on the
    server, open / share / e-mail the PDF, edit or delete old ones. They also show on the computer under Transactions > Quotations.

WHAT YOU NEED FIRST
  1. The office computer must run the UPDATED program (gasmgr new.py / the exe built from it) with
     Utilities > "Allow other computers" switched ON and a password set.
  2. The phone must reach the computer: same Wi-Fi, or from anywhere with Tailscale on both.
  3. For e-mail buttons: fill Utilities > Email settings in the program once.

BUILD THE APK  (choose one)
  A) Android Studio: File > Open > this folder, wait for the sync, Build > Build APK(s). (You already have Android Studio/JDK.)
  B) GitHub (no software): upload ALL files including the hidden .github folder, Actions > "Build APK" > Run workflow,
     download "LPG-Manager-apk".

INSTALL & FIRST USE
  Copy app-debug.apk to the phone, open it, allow "Install unknown apps" if asked.
  Open "LPG Manager": Server address = the address shown in the program (e.g. http://100.101.102.103:8765/), Password = your program password.
  The phone stays signed in for 60 days of use; changing the program password signs every phone out.

NOTES
  - Debug APK for your own phones (not Play Store). Min Android 8.0.
  - If the server is off or unreachable the app shows a clear message; nothing is stored on the phone except the server address and the sign-in token.
  - Licence: the program's licence lock applies as usual - the app works only while the office computer is licensed.
