// ============================================================
//  Arte Amaz — Cloud Functions (Node.js 20)
//  Deploy: firebase deploy --only functions
// ============================================================
const { onCall, HttpsError } = require("firebase-functions/v2/https");
const { initializeApp }      = require("firebase-admin/app");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

initializeApp();
const db = getFirestore();

// ── 1. createOrderAndTickets ─────────────────────────────────────────────────
exports.createOrderAndTickets = onCall(async (request) => {
  const { eventId, ticketTypeId, quantity, userId } = request.data;
  if (!eventId || !ticketTypeId || !quantity || !userId)
    throw new HttpsError("invalid-argument", "Faltan parámetros");

  const ttRef = db.collection("events").doc(eventId)
                  .collection("ticketTypes").doc(ticketTypeId);

  return db.runTransaction(async (tx) => {
    const ttSnap = await tx.get(ttRef);
    if (!ttSnap.exists) throw new HttpsError("not-found", "Tipo de ticket no encontrado");

    const tt = ttSnap.data();
    const available = tt.capacity - tt.sold;
    if (available < quantity)
      throw new HttpsError("resource-exhausted", `Solo quedan ${available} entradas`);

    // Crear orden
    const orderRef = db.collection("orders").doc();
    tx.set(orderRef, {
      userId, eventId, ticketTypeId, quantity,
      status: "CONFIRMED",
      total: tt.price * quantity,
      currency: tt.currency,
      createdAt: FieldValue.serverTimestamp()
    });

    // Crear tickets
    const ticketIds = [];
    for (let i = 0; i < quantity; i++) {
      const tRef = db.collection("tickets").doc();
      const code = `${eventId.substring(0,4)}-${tRef.id.substring(0,8)}`.toUpperCase();
      tx.set(tRef, {
        ticketTypeId, ticketTypeName: tt.name,
        eventId, userId, orderId: orderRef.id,
        code, status: "ISSUED",
        walletObjectId: "", walletSaveUrl: "",
        createdAt: FieldValue.serverTimestamp()
      });
      ticketIds.push(tRef.id);
    }

    // Actualizar contador vendidos
    tx.update(ttRef, { sold: FieldValue.increment(quantity) });

    return { orderId: orderRef.id, ticketIds };
  });
});

// ── 2. getWalletSaveUrl ──────────────────────────────────────────────────────
exports.getWalletSaveUrl = onCall(async (request) => {
  const { ticketId } = request.data;
  if (!ticketId) throw new HttpsError("invalid-argument", "ticketId requerido");

  const snap = await db.collection("tickets").doc(ticketId).get();
  if (!snap.exists) throw new HttpsError("not-found", "Ticket no encontrado");

  // TODO: integrar Google Wallet API con JWT firmado
  // Por ahora retorna una URL placeholder
  const saveUrl = `https://pay.google.com/gp/v/save/PLACEHOLDER_JWT_${ticketId}`;
  await db.collection("tickets").doc(ticketId).update({ walletSaveUrl: saveUrl });

  return { saveUrl };
});

// ── 3. scanTicket ─────────────────────────────────────────────────────────────
exports.scanTicket = onCall(async (request) => {
  const { code, staffId } = request.data;
  if (!code) throw new HttpsError("invalid-argument", "code requerido");

  const query = await db.collection("tickets").where("code", "==", code).get();
  if (query.empty)
    return { success: false, message: "Ticket no encontrado" };

  const ticketDoc  = query.docs[0];
  const ticket     = ticketDoc.data();

  if (ticket.status === "USED")
    return { success: false, message: "Este ticket ya fue utilizado", attendeeName: "" };

  if (ticket.status === "REFUNDED")
    return { success: false, message: "Este ticket fue reembolsado", attendeeName: "" };

  // Marcar como usado
  await ticketDoc.ref.update({
    status: "USED",
    usedAt: FieldValue.serverTimestamp(),
    scannedBy: staffId
  });

  // Obtener nombre del asistente
  const userSnap = await db.collection("users").doc(ticket.userId).get();
  const attendeeName = userSnap.exists ? userSnap.data().displayName : "";

  return { success: true, message: "Ingreso registrado correctamente", attendeeName };
});
