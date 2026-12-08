const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_workshop_1";
const BOB_UID = "bob_workshop_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function makeOrderPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  const nowMillis = Date.now() - 5000;
  return {
    userId: uid,
    orderNo: "RO-1",
    date: "03/12/2026",
    customerName: "Rajesh Kumar",
    phone: "9876543210",
    address: "Line Bazar, Purnea",
    vehicleRegNo: "BR-11-AB-1234",
    jobType: "Insurance Claim",
    policyType: "Cashless",
    insuranceCompany: "ICICI Lombard",
    claimRefNo: "CLM-9988",
    policyNumber: "POL-445566",
    policyExpiryDate: "31/12/2026",
    surveyorName: "Amit Verma",
    surveyorPhone: "9876501234",
    surveyStage: "Work Approved",
    chassisNo: "MA3EJKD1S00123456",
    engineNo: "K12MN445566",
    carModel: "Maruti Swift",
    colour: "Pearl White",
    kmsDriven: "42500",
    entryDate: "03/12/2026",
    exitDate: "",
    workStatus: "Estimate Given",
    followUpDate: "05/12/2026",
    followUpStatus: "Pending Call",
    followUpNotes: "Confirm bumper approval",
    lastContactedDate: "03/12/2026",
    pinned: false,
    workLines: [
      { id: "w1", description: "Front bumper denting", type: "Denting", amount: 2500, taskStatus: "In Progress" },
      { id: "w2", description: "Front bumper repaint", type: "Painting", amount: 4500, taskStatus: "Pending" },
    ],
    additionalWorkLines: [],
    parts: [
      {
        id: "p1",
        partName: "Bumper Clip",
        qty: 4,
        rate: 150,
        suppliedBy: "Workshop",
        status: "Fitted",
      },
    ],
    payments: [
      {
        id: "pay1",
        date: "03/12/2026",
        mode: "UPI",
        reference: "UPI-112233",
        receivedBy: "Mithu Mallik",
        amount: 2000,
      },
    ],
    createdAtMillis: nowMillis,
    updatedAtMillis: nowMillis,
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

test("Unauthenticated user cannot read or write repairOrders", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("repairOrders").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("repairOrders")
      .doc("order-1")
      .set(makeOrderPayload(ALICE_UID))
  );
});

test("Owner can create, list, get, update, and delete valid repairOrder", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const colRef = aliceDb.collection("users").doc(ALICE_UID).collection("repairOrders");

  // List empty collection succeeds
  await assertSucceeds(colRef.get());

  // Create valid order without @DocumentId 'id' field
  await assertSucceeds(colRef.doc("order-1").set(makeOrderPayload(ALICE_UID)));

  // Get and list succeed
  await assertSucceeds(colRef.doc("order-1").get());
  await assertSucceeds(colRef.get());

  // Partial update preserving createdAt and createdAtMillis succeeds, including manual pin toggle
  await assertSucceeds(
    colRef.doc("order-1").update({
      workStatus: "In Progress",
      followUpStatus: "Awaiting Approval",
      pinned: true,
      updatedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete succeeds
  await assertSucceeds(colRef.doc("order-1").delete());
});

test("Rejects @DocumentId 'id' field, invalid status, future timestamps, oversized workLines, and ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const colRef = aliceDb.collection("users").doc(ALICE_UID).collection("repairOrders");

  // Extra 'id' field
  await assertFails(
    colRef.doc("order-bad-id").set(makeOrderPayload(ALICE_UID, { id: "order-bad-id" }))
  );

  // Invalid workStatus and followUpStatus
  await assertFails(
    colRef.doc("order-bad-status").set(makeOrderPayload(ALICE_UID, { workStatus: "Hacked" }))
  );
  await assertFails(
    colRef.doc("order-bad-followup").set(makeOrderPayload(ALICE_UID, { followUpStatus: "BadFollowUp" }))
  );

  // Non-boolean pinned rejected
  await assertFails(
    colRef.doc("order-bad-pinned").set(makeOrderPayload(ALICE_UID, { pinned: "yes" }))
  );

  // Invalid jobType, policyType, and surveyStage rejected
  await assertFails(
    colRef.doc("order-bad-jobtype").set(makeOrderPayload(ALICE_UID, { jobType: "Third Party" }))
  );
  await assertFails(
    colRef.doc("order-bad-policytype").set(makeOrderPayload(ALICE_UID, { policyType: "ZeroDepOnly" }))
  );
  await assertFails(
    colRef.doc("order-bad-surveystage").set(makeOrderPayload(ALICE_UID, { surveyStage: "SettledMagic" }))
  );

  // Future createdAt
  await assertFails(
    colRef.doc("order-future").set(
      makeOrderPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // More than 30 work lines
  const tooManyWorkLines = Array.from({ length: 31 }, (_, i) => ({
    id: `w${i}`,
    description: `Work ${i}`,
    type: "Denting",
    amount: 100,
  }));
  await assertFails(
    colRef.doc("order-31").set(makeOrderPayload(ALICE_UID, { workLines: tooManyWorkLines }))
  );

  // Valid create, then immutable createdAt tamper fails
  await assertSucceeds(colRef.doc("order-imm").set(makeOrderPayload(ALICE_UID)));
  await assertFails(
    colRef.doc("order-imm").update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Shadow update with ghost field fails
  await assertFails(
    colRef.doc("order-imm").update({
      isAdminVerified: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Cross-user access is strictly denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("repairOrders")
      .doc("alice-order-1")
      .set(makeOrderPayload(ALICE_UID))
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("repairOrders").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("repairOrders")
      .doc("alice-order-1")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("repairOrders")
      .doc("alice-order-1")
      .update({ workStatus: "Delivered", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("repairOrders")
      .doc("alice-order-1")
      .delete()
  );
});

test("Owner can manage workshopMeta vendor catalog and cross-user access is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const metaRef = aliceDb.collection("users").doc(ALICE_UID).collection("workshopMeta").doc("vendors");

  await assertSucceeds(
    metaRef.set({
      userId: ALICE_UID,
      customCategories: ["Body & Panels", "Custom Glass Shop"],
      vendors: [{ id: "v1", name: "Gupta Auto Spares", category: "Body & Panels", phone: "9876500000", notes: "Fast delivery" }],
      deletedVendorKeys: [],
      screwSizes: ["1 inch", "1.5 inch", "2 inch"],
      nutBoltSizes: ["8 No.", "10 No.", "12 No."],
      updatedAtMillis: Date.now() - 2000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(metaRef.get());
  await assertSucceeds(
    metaRef.update({
      customCategories: ["Body & Panels", "Custom Glass Shop", "Bumper Market"],
      vendors: [],
      deletedVendorKeys: ["gupta auto spares"],
      screwSizes: ["1 inch", "2 inch", "2.5 inch"],
      nutBoltSizes: ["10 No.", "12 No."],
      updatedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workshopMeta").doc("vendors").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workshopMeta").doc("vendors").set({
      userId: ALICE_UID,
      customCategories: ["Hacked"],
      vendors: [],
      updatedAtMillis: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Legacy vendorBills collection is locked down by default deny", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const billsCol = aliceDb.collection("users").doc(ALICE_UID).collection("vendorBills");
  await assertFails(billsCol.get());
  await assertFails(billsCol.doc("bill-1").set({ userId: ALICE_UID, billNo: "INV-1" }));
});

test("RepairOrder supports materialUsages and includeMaterialsInReceipt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const orderRef = aliceDb.collection("users").doc(ALICE_UID).collection("repairOrders").doc("ord-mat-1");

  await assertSucceeds(
    orderRef.set(
      makeOrderPayload(ALICE_UID, {
        materialUsages: [
          {
            id: "mu-1",
            materialId: "mat-1",
            materialName: "Gypsum Screws",
            category: "Fasteners & Screws",
            sizeVariant: "1.5 inch",
            stage: "During Active Repair",
            qty: 20,
            unitRate: 2,
          },
        ],
        includeMaterialsInReceipt: false,
      })
    )
  );

  await assertSucceeds(
    orderRef.update({
      includeMaterialsInReceipt: true,
      updatedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertFails(
    orderRef.update({
      includeMaterialsInReceipt: "yes",
      updatedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Owner can manage materials inventory and cross-user access is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);
  const matRef = aliceDb.collection("users").doc(ALICE_UID).collection("materials").doc("mat-1");

  await assertSucceeds(
    matRef.set({
      userId: ALICE_UID,
      name: "Gypsum Screws",
      category: "Fasteners & Screws",
      sizeVariant: "1.5 inch",
      unitRate: 2.5,
      sizeRates: { "1 inch": 2, "1.5 inch": 3, "2 inch": 4 },
      stockQty: 200,
      lowStockThreshold: 50,
      notes: "Box of 200",
      createdAtMillis: Date.now() - 3000,
      updatedAtMillis: Date.now() - 3000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(matRef.get());
  await assertSucceeds(
    matRef.update({
      stockQty: 180,
      sizeRates: { "1 inch": 2.5, "1.5 inch": 3.5, "2 inch": 4.5 },
      updatedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject negative stock or non-map sizeRates
  await assertFails(
    matRef.update({
      stockQty: -5,
      updatedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    matRef.update({
      sizeRates: "invalid",
      updatedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("materials").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("materials").doc("mat-1").delete());

  await assertSucceeds(matRef.delete());
});

test("Owner can write and clear deletedOrders tombstones with cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const tombRef = aliceDb.collection("users").doc(ALICE_UID).collection("deletedOrders").doc("ord-dead-1");

  await assertSucceeds(
    tombRef.set({
      userId: ALICE_UID,
      orderId: "ord-dead-1",
      deletedAtMillis: Date.now() - 2000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(tombRef.get());

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("deletedOrders").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("deletedOrders").doc("ord-dead-1").delete()
  );

  await assertSucceeds(tombRef.delete());
});

test("RepairOrder supports lump-sum package deal fields and rejects invalid values", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const orderRef = aliceDb.collection("users").doc(ALICE_UID).collection("repairOrders").doc("ord-lump-1");

  await assertSucceeds(
    orderRef.set(
      makeOrderPayload(ALICE_UID, {
        isLumpSumDeal: true,
        lumpSumAmount: 12000,
        lumpSumReceiptMode: "COMBINED_PACKAGE",
      })
    )
  );

  await assertSucceeds(
    orderRef.update({
      lumpSumAmount: 11500.5,
      lumpSumReceiptMode: "ITEMIZED_WITH_ADJUSTMENT",
      updatedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertFails(
    orderRef.update({
      lumpSumAmount: -100,
      updatedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  await assertFails(
    orderRef.update({
      lumpSumReceiptMode: "INVALID_MODE",
      updatedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

