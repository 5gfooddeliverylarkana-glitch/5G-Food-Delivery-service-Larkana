const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_1";
const ADMIN_EMAIL = "muhammadmaazdasti@gmail.com";
const RIDER_UID = "rider_uid_1";
const RIDER_EMAIL = "rider1@gmail.com";
const OTHER_RIDER_UID = "rider_uid_2";
const OTHER_RIDER_EMAIL = "rider2@gmail.com";
const CUST_A_UID = "cust_a_1";
const CUST_B_UID = "cust_b_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function riderContext(uid = RIDER_UID, email = RIDER_EMAIL) {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: true,
  });
}

function customerContext(uid = CUST_A_UID, email = "customerA@gmail.com") {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: true,
  });
}

function validCustomerRequestPayload(customerId = CUST_A_UID, past = new Date(Date.now() - 2000)) {
  return {
    orderNumber: "5G-104201",
    customerId,
    customerEmail: "customera@gmail.com",
    customerName: "Ali Raza",
    customerPhone: "03001234567",
    itemsSummary: "2x Chicken Biryani from Al-Noor, 1x Pepsi 1.5L from Al-Madina Mart, Panadol strip",
    orderDescription: "",
    quantity: 1,
    billItems: [],
    billConfirmed: false,
    itemsAmountPkr: 0,
    deliveryChargePkr: 100,
    totalAmountPkr: 100,
    paymentMethod: "Cash on Delivery",
    paymentStatus: "COD",
    transactionId: "",
    paymentProofBase64: "",
    deliveryAddress: "House 14, Empire Road, Larkana",
    customerLat: 27.5570,
    customerLng: 68.2028,
    locationSource: "GPS",
    status: "PENDING",
    shoppingStatus: "NOT_STARTED",
    assignedRiderId: "",
    assignedRiderUid: "",
    createdAt: past,
    updatedAt: past,
  };
}

function validRiderPayload(email = RIDER_EMAIL, past = new Date(Date.now() - 5000)) {
  return {
    name: "Bilal Ahmed",
    phone: "03121234567",
    email,
    vehicleInfo: "Honda CD-70 (LRK-442)",
    active: true,
    sharingLocation: false,
    uid: "",
    createdAt: past,
    updatedAt: past,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("riders").get());
  await assertFails(unauthDb.collection("settings").doc("config").get());
  await assertFails(unauthDb.collection("orders").doc("order_1").set(validCustomerRequestPayload()));
});

test("Email spoofing: unverified admin email cannot access admin collections", async () => {
  const spoofAdmin = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofAdmin.collection("orders").get());
  await assertFails(spoofAdmin.collection("riders").doc("rider_1").set(validRiderPayload()));
});

test("Customer submits request without guessing prices; rejects forged bills or Rider PII", async () => {
  const custADb = customerContext(CUST_A_UID).firestore();
  const past = new Date(Date.now() - 2000);

  // Valid request with no prices (itemsAmountPkr == 0, billConfirmed == false)
  await assertSucceeds(
    custADb.collection("orders").doc("ord_req_1").set(validCustomerRequestPayload(CUST_A_UID, past))
  );

  // Customer cannot self-confirm bill or forge itemsAmountPkr
  await assertFails(
    custADb.collection("orders").doc("ord_forged_bill").set({
      ...validCustomerRequestPayload(CUST_A_UID, past),
      billConfirmed: true,
      itemsAmountPkr: 500,
      totalAmountPkr: 600,
    })
  );

  // Customer cannot inject Rider PII or ghost fields
  await assertFails(
    custADb.collection("orders").doc("ord_ghost").set({
      ...validCustomerRequestPayload(CUST_A_UID, past),
      assignedRiderName: "Leak Name",
    })
  );
});

test("Admin multi-shop itemized billing, bill updates, confirmation, and Customer Easypaisa proof submission", async () => {
  const adminDb = adminContext().firestore();
  const custADb = customerContext(CUST_A_UID).firestore();
  const t1 = new Date(Date.now() - 10000);
  const t2 = new Date(Date.now() - 5000);
  const t3 = new Date(Date.now() - 2000);

  await assertSucceeds(
    custADb.collection("orders").doc("ord_bill").set(validCustomerRequestPayload(CUST_A_UID, t1))
  );

  // Admin adds items from multiple shops & updates price before final confirmation
  const multiShopItems = [
    { itemName: "Chicken Biryani", shopName: "Al-Noor Biryani", quantity: 2, pricePkr: 400, notes: "Spicy" },
    { itemName: "Pepsi 1.5L", shopName: "Al-Madina Mart", quantity: 1, pricePkr: 220, notes: "Chilled" },
    { itemName: "Panadol Strip", shopName: "City Medical", quantity: 1, pricePkr: 80, notes: "" },
  ];
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_bill").update({
      billItems: multiShopItems,
      quantity: 4,
      itemsAmountPkr: 1100,
      deliveryChargePkr: 120,
      totalAmountPkr: 1220,
      billConfirmed: false,
      updatedAt: t2,
    })
  );

  // Customer cannot submit Easypaisa proof as VERIFIED or before billConfirmed
  await assertFails(
    custADb.collection("orders").doc("ord_bill").update({
      paymentMethod: "Online Payment - Easypaisa",
      paymentStatus: "VERIFIED",
      transactionId: "EP123456",
      updatedAt: t2,
    })
  );

  // Admin confirms final bill amount
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_bill").update({
      billConfirmed: true,
      updatedAt: t2,
    })
  );

  // Customer now chooses Easypaisa on final bill -> stays PENDING_VERIFICATION
  await assertSucceeds(
    custADb.collection("orders").doc("ord_bill").update({
      paymentMethod: "Online Payment - Easypaisa",
      paymentStatus: "PENDING_VERIFICATION",
      transactionId: "EP99338811",
      paymentProofBase64: "ZmFrZXByb29m",
      updatedAt: t3,
    })
  );

  // Admin privately verifies Easypaisa payment
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_bill").update({
      paymentStatus: "VERIFIED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Privacy enforcement: Customer cannot read rider profile/dispatches; Rider sees assigned customer; Live GPS stops after DELIVERED", async () => {
  const adminDb = adminContext().firestore();
  const custADb = customerContext(CUST_A_UID).firestore();
  const custBDb = customerContext(CUST_B_UID, "customerb@gmail.com").firestore();
  const riderDb = riderContext(RIDER_UID, RIDER_EMAIL).firestore();
  const otherRiderDb = riderContext(OTHER_RIDER_UID, OTHER_RIDER_EMAIL).firestore();
  const t1 = new Date(Date.now() - 10000);
  const t2 = new Date(Date.now() - 5000);
  const t3 = new Date(Date.now() - 2000);

  await assertSucceeds(adminDb.collection("riders").doc("rider_1").set(validRiderPayload(RIDER_EMAIL, t1)));

  // Customers NEVER have read access to /riders or /riders/rider_1/dispatches
  await assertFails(custADb.collection("riders").doc("rider_1").get());
  await assertFails(custADb.collection("riders").doc("rider_1").collection("dispatches").get());

  // Rider links their auth UID on sign-in
  await assertSucceeds(riderDb.collection("riders").where("email", "==", RIDER_EMAIL).get());
  await assertSucceeds(riderDb.collection("riders").doc("rider_1").update({ uid: RIDER_UID, updatedAt: t2 }));
  await assertSucceeds(
    riderDb.collection("rider_users").doc(RIDER_UID).set({
      uid: RIDER_UID,
      riderId: "rider_1",
      email: RIDER_EMAIL,
      createdAt: t2,
      updatedAt: t2,
    })
  );

  await assertSucceeds(custADb.collection("orders").doc("ord_flow").set(validCustomerRequestPayload(CUST_A_UID, t1)));

  // Admin assigns order using opaque riderId/riderUid + private dispatch pointer (zero rider name/phone on /orders)
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_flow").update({
      status: "ASSIGNED",
      assignedRiderId: "rider_1",
      assignedRiderUid: RIDER_UID,
      updatedAt: t2,
    })
  );
  await assertSucceeds(
    adminDb.collection("riders").doc("rider_1").collection("dispatches").doc("ord_flow").set({
      orderId: "ord_flow",
      riderId: "rider_1",
      riderEmail: RIDER_EMAIL,
      orderNumber: "5G-104201",
      createdAt: t2,
      updatedAt: t2,
    })
  );

  // Assigned rider reads private dispatch + gets customer order; unrelated rider & Customer B are denied
  await assertSucceeds(
    riderDb.collection("riders").doc("rider_1").collection("dispatches").where("riderEmail", "==", RIDER_EMAIL).get()
  );
  await assertSucceeds(riderDb.collection("orders").doc("ord_flow").get());
  await assertFails(otherRiderDb.collection("orders").doc("ord_flow").get());
  await assertFails(otherRiderDb.collection("riders").doc("rider_1").collection("dispatches").get());
  await assertFails(custBDb.collection("orders").doc("ord_flow").get());

  // Rider cannot tamper with bill amounts or skip DELIVERED
  await assertFails(
    riderDb.collection("orders").doc("ord_flow").update({ itemsAmountPkr: 9999, totalAmountPkr: 10099, updatedAt: t3 })
  );
  await assertFails(
    riderDb.collection("orders").doc("ord_flow").update({ status: "DELIVERED", shoppingStatus: "COMPLETED", updatedAt: t3 })
  );

  // Rider accepts -> starts shopping -> shares live GPS -> confirms items purchased -> marks delivered
  await assertSucceeds(
    riderDb.collection("orders").doc("ord_flow").update({ status: "ACCEPTED", updatedAt: t3 })
  );
  await assertSucceeds(
    riderDb.collection("orders").doc("ord_flow").update({ shoppingStatus: "SHOPPING", updatedAt: t3 })
  );
  await assertSucceeds(
    riderDb.collection("orders").doc("ord_flow").update({
      riderLat: 27.559,
      riderLng: 68.205,
      riderLocationUpdatedAt: t3,
      updatedAt: t3,
    })
  );
  await assertSucceeds(
    riderDb.collection("orders").doc("ord_flow").update({
      status: "PICKED_UP",
      shoppingStatus: "ITEMS_PURCHASED",
      updatedAt: t3,
    })
  );
  await assertSucceeds(
    riderDb.collection("orders").doc("ord_flow").update({
      status: "DELIVERED",
      shoppingStatus: "COMPLETED",
      updatedAt: t3,
    })
  );

  // Live GPS stops: post-delivery GPS writes are blocked
  await assertFails(
    riderDb.collection("orders").doc("ord_flow").update({
      riderLat: 27.560,
      riderLng: 68.206,
      riderLocationUpdatedAt: t3,
      updatedAt: t3,
    })
  );
});

test("Rider Management RBAC: Only Admin can add, edit, activate, deactivate, remove riders; riders cannot self-register or access admin controls", async () => {
  const adminDb = adminContext().firestore();
  const riderDb = riderContext(RIDER_UID, RIDER_EMAIL).firestore();
  const otherRiderDb = riderContext(OTHER_RIDER_UID, OTHER_RIDER_EMAIL).firestore();
  const outsiderDb = customerContext("outsider_uid", "outsider@gmail.com").firestore();
  const t1 = new Date(Date.now() - 10000);
  const t2 = new Date(Date.now() - 5000);

  // Outsider or existing rider CANNOT self-register or create rider accounts
  await assertFails(outsiderDb.collection("riders").doc("self_reg_1").set(validRiderPayload("outsider@gmail.com", t1)));
  await assertFails(riderDb.collection("riders").doc("other_r_1").set(validRiderPayload("friend@gmail.com", t1)));

  // Only Admin can create riders
  await assertSucceeds(adminDb.collection("riders").doc("rider_1").set(validRiderPayload(RIDER_EMAIL, t1)));
  await assertSucceeds(adminDb.collection("riders").doc("rider_2").set(validRiderPayload(OTHER_RIDER_EMAIL, t1)));

  // Rider claims own UID on first sign-in
  await assertSucceeds(riderDb.collection("riders").doc("rider_1").update({ uid: RIDER_UID, updatedAt: t2 }));
  await assertSucceeds(
    riderDb.collection("rider_users").doc(RIDER_UID).set({
      uid: RIDER_UID,
      riderId: "rider_1",
      email: RIDER_EMAIL,
      createdAt: t2,
      updatedAt: t2,
    })
  );

  // Rider CANNOT edit their own profile fields (name, phone, active, email), edit rider_2, delete riders, or access Admin collections
  await assertFails(riderDb.collection("riders").doc("rider_1").update({ name: "Hacked Name", updatedAt: t2 }));
  await assertFails(riderDb.collection("riders").doc("rider_1").update({ active: false, updatedAt: t2 }));
  await assertFails(riderDb.collection("riders").doc("rider_2").update({ active: false, updatedAt: t2 }));
  await assertFails(riderDb.collection("riders").doc("rider_1").delete());
  await assertFails(riderDb.collection("riders").doc("rider_2").get());
  await assertFails(riderDb.collection("riders").get());
  await assertFails(riderDb.collection("orders").get());
  await assertFails(riderDb.collection("admins").doc(RIDER_UID).set({
    uid: RIDER_UID,
    email: RIDER_EMAIL,
    addedBy: RIDER_UID,
    createdAt: t2,
  }));
  await assertFails(riderDb.collection("settings").doc("config").set({
    deliveryChargePkr: 999,
    expressNote: "Hacked",
    whatsappNumber: "03000000000",
    paymentMethods: ["Cash"],
    updatedBy: RIDER_UID,
    updatedAt: t2,
  }));

  // Create order & assign to rider_1; verify rider_2 CANNOT see it
  await assertSucceeds(outsiderDb.collection("orders").doc("ord_rbac").set(validCustomerRequestPayload("outsider_uid", t1)));
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_rbac").update({
      status: "ASSIGNED",
      assignedRiderId: "rider_1",
      assignedRiderUid: RIDER_UID,
      updatedAt: t2,
    })
  );
  await assertSucceeds(
    adminDb.collection("riders").doc("rider_1").collection("dispatches").doc("ord_rbac").set({
      orderId: "ord_rbac",
      riderId: "rider_1",
      riderEmail: RIDER_EMAIL,
      orderNumber: "5G-104201",
      createdAt: t2,
      updatedAt: t2,
    })
  );
  await assertSucceeds(riderDb.collection("orders").doc("ord_rbac").get());
  await assertFails(otherRiderDb.collection("orders").doc("ord_rbac").get());

  // Admin can edit rider profile details
  await assertSucceeds(
    adminDb.collection("riders").doc("rider_1").update({
      name: "Bilal Ahmed Khan",
      phone: "03129998887",
      vehicleInfo: "Honda CG-125",
      updatedAt: t2,
    })
  );

  // Admin deactivates rider_1 -> rider_1 immediately loses access to assigned order updates/reads
  await assertSucceeds(
    adminDb.collection("riders").doc("rider_1").update({
      active: false,
      sharingLocation: false,
      updatedAt: t2,
    })
  );
  await assertFails(riderDb.collection("orders").doc("ord_rbac").get());
  await assertFails(riderDb.collection("orders").doc("ord_rbac").update({ status: "ACCEPTED", updatedAt: t2 }));

  // Admin reactivates rider_1, then removes rider_2
  await assertSucceeds(adminDb.collection("riders").doc("rider_1").update({ active: true, updatedAt: t2 }));
  await assertSucceeds(riderDb.collection("orders").doc("ord_rbac").get());
  await assertSucceeds(adminDb.collection("riders").doc("rider_2").delete());
});

