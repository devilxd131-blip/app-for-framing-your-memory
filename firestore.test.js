const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "anitahansraj888@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProductPayload(now) {
  return {
    name: "Walnut Gallery",
    size: "8×10 in",
    material: "Solid Walnut",
    colorHex: "#6B4A32",
    price: 1299,
    stock: 15,
    description: "Hand-finished American walnut moulding.",
    styleTag: "Bestseller",
    createdAt: now,
    updatedAt: now,
  };
}

function validOrderPayload(uid, now) {
  return {
    userId: uid,
    customerEmail: "alice@example.com",
    customerName: "Alice",
    phone: "+919876543210",
    fulfillmentType: "delivery",
    address: "42 Park Street, Bengaluru 560001",
    paymentMethod: "upi_qr",
    paymentStatus: "verification_pending",
    upiVpa: "alice@okaxis",
    upiTxnRef: "UTR419283746512",
    couponCode: "FRAME50",
    paid: false,
    stockDeducted: false,
    refundedToWallet: false,
    status: "Placed",
    subtotal: 1599,
    couponDiscount: 50,
    walletUsed: 0,
    total: 1549,
    items: [
      {
        productId: "prod_walnut",
        name: "Walnut Gallery",
        size: "8×10 in",
        material: "Solid Walnut",
        colorHex: "#6B4A32",
        matStyle: "Gallery Cream",
        frameThickness: "1 in",
        frameDesign: "Classic Grain",
        boardType: "MDF Board",
        laminationType: "Resin Lamination",
        laminationPrice: 300,
        qty: 1,
        unitPrice: 1599,
        photoPreviewBase64: "",
      },
    ],
    createdAt: now,
    updatedAt: now,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Pricing config & coupons: staff can create/update; customers can read only", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("studio_config").doc("pricing").set({
      resinPrice: 300,
      mattePrice: 120,
      glossyPrice: 150,
      sparklePrice: 250,
      mdfBoardPrice: 80,
      particleBoardPrice: 40,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("studio_config").doc("pricing").get());
  await assertFails(
    aliceDb.collection("studio_config").doc("pricing").update({
      resinPrice: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    adminDb.collection("coupons").doc("WELCOME10").set({
      code: "WELCOME10",
      description: "10% off on any frame size",
      discountType: "percent",
      discountValue: 10,
      applicableSize: "All",
      minOrder: 500,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("coupons").get());
  await assertFails(aliceDb.collection("coupons").doc("WELCOME10").delete());
});

test("Wallet: owner can init with 0 and debit only; cannot self-credit; staff can refund returns", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Customer cannot initialize wallet with free money
  await assertFails(
    aliceDb.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      balance: 5000,
      updatedAt: now,
    })
  );

  // Customer initializes own wallet at 0
  await assertSucceeds(
    aliceDb.collection("wallets").doc(ALICE_UID).set({
      userId: ALICE_UID,
      balance: 0,
      updatedAt: now,
    })
  );

  // Customer cannot self-credit wallet
  await assertFails(
    aliceDb.collection("wallets").doc(ALICE_UID).update({
      balance: 1000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Staff credits refund for returned order
  await assertSucceeds(
    adminDb.collection("wallets").doc(ALICE_UID).update({
      balance: 1549,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    adminDb.collection("wallets").doc(ALICE_UID).collection("transactions").doc("tx_refund_1").set({
      userId: ALICE_UID,
      type: "refund",
      amount: 1549,
      orderId: "order_1",
      note: "Return refund to wallet",
      createdAt: new Date(Date.now() - 400),
    })
  );

  // Owner can debit own wallet and log debit tx
  await assertSucceeds(
    aliceDb.collection("wallets").doc(ALICE_UID).update({
      balance: 549,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    aliceDb.collection("wallets").doc(ALICE_UID).collection("transactions").doc("tx_debit_1").set({
      userId: ALICE_UID,
      type: "debit",
      amount: 1000,
      orderId: "order_2",
      note: "Applied to order #2",
      createdAt: new Date(Date.now() - 200),
    })
  );

  // Bob cannot read Alice's wallet or transactions
  await assertFails(bobDb.collection("wallets").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("wallets").doc(ALICE_UID).collection("transactions").get());
});

test("Orders & Return flow: customer requests return on Delivered; staff marks Returned & refunds", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(aliceDb.collection("orders").doc("order_1").set(validOrderPayload(ALICE_UID, now)));

  // Cannot request return before Delivered
  await assertFails(
    aliceDb.collection("orders").doc("order_1").update({
      status: "Return Requested",
      returnReason: "Changed mind",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Staff delivers order
  await assertSucceeds(
    adminDb.collection("orders").doc("order_1").update({
      status: "Delivered",
      paid: true,
      paymentStatus: "paid",
      stockDeducted: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Customer requests return on Delivered order
  await assertSucceeds(
    aliceDb.collection("orders").doc("order_1").update({
      status: "Return Requested",
      returnReason: "Frame size mismatch",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Staff completes return & marks refundedToWallet
  await assertSucceeds(
    adminDb.collection("orders").doc("order_1").update({
      status: "Returned",
      refundedToWallet: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Catalog products: verified admin writes; unauth & customer writes rejected", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauth.collection("products").get());
  await assertSucceeds(adminDb.collection("products").doc("p1").set(validProductPayload(now)));
  await assertSucceeds(aliceDb.collection("products").get());
  await assertFails(aliceDb.collection("products").doc("p1").update({ stock: 99, updatedAt: now }));
});
