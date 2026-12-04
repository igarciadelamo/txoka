---
layout: default
title: Txoka privacy policy
permalink: /privacy/
---

# Txoka privacy policy

Applies to Txoka for Android, distributed on Google Play. This page is the policy URL declared in
Play Console and must stay publicly reachable without a login.

Last updated: 30 November 2026

## English

Txoka shares a contact card over NFC or QR and keeps the cards you receive. It is local-first:
there is no account and no server.

### What the app stores on your phone

- You can keep two personal cards, Leisure and Work. Each stores its own name, phone, email,
  LinkedIn and Instagram handles, colours and supported appearance settings. Txoka remembers
  which card you selected for sharing.
- Your sharing preferences, such as requiring the device to be unlocked before sharing.
- The cards you receive: the same fields as above, plus the date you received them and any note you
  add.
- Your private library organisation: category names, icons and flat or gradient colours, category
  and card order, which category each card belongs to, favourites and the chosen library view.
  These preferences stay in a separate local DataStore; they do not alter the received contact.

### What the app does not do

- It has no account and no sign-up.
- It has no `INTERNET` permission and makes no network connections. NFC and QR intentionally share
  contact details directly with another person.
- It has no analytics, advertising, crash reporting or tracking.
- It bundles no third-party SDK that collects data. The libraries it uses (AndroidX, CameraX, Hilt,
  Room, libphonenumber, kotlinx and bundled ZXing) run locally.

### NFC

Cards travel directly from one phone to another over NFC. Nothing passes through a server, and the
other phone stores the card only if its owner accepts it. Private notes, categories, ordering and
favourites are not included in the NFC message.

### QR and camera access

QR codes contain the contact fields and supported card appearance, without private notes,
categories, ordering or favourites. Another scanner may import the basic contact without its appearance.

You can save the selected personal card’s QR code as a PNG in a location you choose with the
Android file picker. Anyone with the image can read and copy the contact details it contains.
To restore a personal card, select Leisure or Work and confirm the card shown in the preview.

Txoka asks for camera permission only when you choose "Use camera". Camera scanning is optional;
you can instead select a QR image through the system file picker without camera or storage
permission. Camera frames and selected images are decoded entirely on your device. Txoka does
not persist or upload those raw frames or images. A decoded contact is stored in Txoka only after
you confirm that you want to save it. Camera and NFC hardware are optional.

### Android backup

If backup is enabled on your device, Android's system backup may copy the app's data to your own
Google account. That copy is controlled by your Google account and by Google's terms; the Txoka
developer cannot access it. It exists so that a reinstall or a new phone can restore your card and
your library, including its private organisation preferences. You can turn backup off in the
system settings of your device.

### Retention and deletion

- Delete either personal card from its editor. To delete an exported QR image, remove the PNG
  from the location where you saved it. Copies already shared can remain with their recipients.
  Received cards are deleted one by one from their detail screen,
  or all at once with "Empty library".
- You can edit or delete categories and change favourites in the library. Deleting a category does
  not delete its contacts; they remain available without that category. Clearing Android app data
  removes the local library and its organisation preferences.
- Uninstalling the app removes its local data.
- A backup copy already made by the system follows your Google account's retention rules; managing
  it is done from your Google account, not from Txoka.

### Children

Txoka is not directed at children and collects no personal data itself.

### Changes

Material changes to this policy will be published at this URL together with a new app version.

### Contact

Isidro García — isidro.garcia@gmail.com

## Español

Txoka comparte una tarjeta de contacto por NFC o QR y guarda las tarjetas que recibes. Es
local-first: no hay cuenta ni servidor.

### Qué guarda la app en tu teléfono

- Puedes guardar dos tarjetas personales, Ocio y Trabajo. Cada una conserva su propio nombre,
  teléfono, correo, usuarios de LinkedIn e Instagram, colores y ajustes de apariencia compatibles.
  Txoka recuerda qué tarjeta has elegido para compartir.
- Tus preferencias de compartición, como exigir que el dispositivo esté desbloqueado para compartir.
- Las tarjetas que recibes: los mismos campos, más la fecha de recepción y la nota que añadas.
- La organización privada de tu biblioteca: nombres, iconos y colores lisos o degradados de las
  categorías, orden de categorías y tarjetas, la categoría de cada tarjeta, favoritas y la vista
  elegida. Estas preferencias permanecen en un DataStore local separado y no cambian el contacto recibido.

### Qué no hace la app

- No tiene cuenta ni registro.
- No tiene permiso de `INTERNET` ni realiza conexiones de red. NFC y QR permiten compartir los
  datos de contacto directamente con otra persona.
- No tiene analítica, publicidad, informes de fallos ni rastreo.
- No incluye ningún SDK de terceros que recoja datos. Las librerías que usa (AndroidX, CameraX,
  Hilt, Room, libphonenumber, kotlinx y ZXing integrado) funcionan en local.

### NFC

Las tarjetas viajan directamente de un teléfono a otro por NFC. Nada pasa por un servidor, y el otro
teléfono solo guarda la tarjeta si su dueño la acepta. Las notas privadas, categorías, orden y
favoritas no se incluyen en el mensaje NFC.

### QR y acceso a la cámara

Los códigos QR contienen los campos de contacto y la apariencia compatible de la tarjeta, sin las
notas privadas, categorías, orden ni favoritas. Otro lector puede importar el contacto básico
sin su apariencia.

Puedes guardar el QR de la tarjeta personal seleccionada como imagen PNG en la ubicación que
elijas con el selector de archivos de Android. Quien tenga la imagen podrá leer y copiar los
datos de contacto que contiene. Para recuperar una tarjeta personal, elige Ocio o Trabajo y
confirma la tarjeta que aparece en la vista previa.

Txoka solo pide permiso de cámara cuando eliges «Usar cámara». El escaneo con cámara es opcional;
también puedes seleccionar una imagen QR con el selector de archivos del sistema, sin permiso de
cámara ni de almacenamiento. Los fotogramas de la cámara y las imágenes seleccionadas se
descodifican íntegramente en tu dispositivo. Txoka no guarda ni sube esos fotogramas o imágenes
originales. Un contacto descodificado solo se guarda en Txoka cuando confirmas que quieres
guardarlo. La cámara y el hardware NFC son opcionales.

### Copia de seguridad de Android

Si la copia de seguridad está activada en tu dispositivo, la copia del sistema de Android puede
guardar los datos de la app en tu propia cuenta de Google. Esa copia la controlan tu cuenta de
Google y sus términos; el desarrollador de Txoka no puede acceder a ella. Existe para que una
reinstalación o un móvil nuevo recuperen tu tarjeta y tu biblioteca, incluidas sus preferencias
privadas de organización. Puedes desactivar la copia en los ajustes del sistema de tu dispositivo.

### Conservación y borrado

- Puedes borrar cada tarjeta personal desde su editor. Para borrar una imagen QR exportada,
  elimina el PNG de la ubicación donde lo guardaste. Quienes hayan recibido una copia pueden
  conservarla. Las tarjetas recibidas se borran de una en una desde su pantalla
  de detalle, o todas a la vez con "Vaciar biblioteca".
- Puedes editar o eliminar categorías y cambiar las favoritas desde la biblioteca. Eliminar una
  categoría no borra sus contactos: siguen disponibles sin esa categoría. Borrar los datos de la
  app desde Android elimina la biblioteca local y sus preferencias de organización.
- Desinstalar la app elimina sus datos locales.
- La copia que el sistema ya haya hecho sigue las reglas de conservación de tu cuenta de Google;
  se gestiona desde tu cuenta, no desde Txoka.

### Menores

Txoka no está dirigida a menores y no recoge datos personales por sí misma.

### Cambios

Los cambios materiales de esta política se publicarán en esta URL junto con una nueva versión de la
app.

### Contacto

Isidro García — isidro.garcia@gmail.com
