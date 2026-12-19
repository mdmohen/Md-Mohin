const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "super_admin_uid";
const ADMIN_EMAIL = "mdmhn910@gmail.com";
const EDITOR_UID = "editor_uid";
const REVIEWER_UID = "reviewer_uid";
const PUBLIC_UID = "citizen_uid";
const SAMPLE_HASH = "a".repeat(64);

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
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

test("Public visitor can list published non-archived activities, but not unpublished or archived", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("activities").doc("hist_1").set({
      title: "সংসদ সদস্য নির্বাচিত",
      description: "কুমিল্লা-১০ আসনের ঐতিহাসিক ঘটনা",
      eventDateIso: "2026-02-12",
      village: "সকল গ্রাম",
      ward: 0,
      category: "ঐতিহাসিক ঘটনা",
      eventType: "HISTORICAL",
      budgetBdt: 0,
      status: "HISTORICAL",
      sourceRef: "যাচাইয়ের অপেক্ষায়",
      verificationStatus: "PENDING_VERIFICATION",
      published: true,
      archived: false,
      createdByUid: ADMIN_UID,
      updatedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("activities").doc("draft_1").set({
      title: "খসড়া কার্যক্রম",
      description: "এখনও প্রকাশিত নয়",
      eventDateIso: "2026-03-01",
      village: "রায়কোট",
      ward: 1,
      category: "রাস্তা ও যোগাযোগ",
      eventType: "DEVELOPMENT",
      budgetBdt: 100000,
      status: "PENDING",
      sourceRef: "অফিস",
      verificationStatus: "PENDING_VERIFICATION",
      published: false,
      archived: false,
      createdByUid: ADMIN_UID,
      updatedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(
    unauthDb.collection("activities")
      .where("published", "==", true)
      .where("archived", "==", false)
      .get()
  );
  await assertFails(unauthDb.collection("activities").get());
  await assertFails(unauthDb.collection("activities").doc("draft_1").get());
});

test("Email spoofing test: unverified admin email cannot create activities", async () => {
  const past = new Date(Date.now() - 2000);
  const spoofDb = spoofedAdminContext().firestore();
  await assertFails(
    spoofDb.collection("activities").doc("spoof_act").set({
      title: "জাল কার্যক্রম",
      description: "অবৈধ অ্যাক্সেস চেষ্টা",
      eventDateIso: "2026-02-20",
      village: "রায়কোট",
      ward: 2,
      category: "শিক্ষা",
      eventType: "DEVELOPMENT",
      budgetBdt: 50000,
      status: "PENDING",
      sourceRef: "অজানা",
      verificationStatus: "PENDING_VERIFICATION",
      published: true,
      archived: false,
      createdByUid: "spoof_uid",
      updatedByUid: "spoof_uid",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Verified Super Admin can create, verify, and update activities, and rejects extra ghost fields", async () => {
  const past = new Date(Date.now() - 2000);
  const adminDb = adminContext().firestore();

  await assertSucceeds(
    adminDb.collection("activities").doc("act_1").set({
      title: "সড়ক মেরামত কার্যক্রম",
      description: "ওয়ার্ড ৩ এর গ্রামীণ সড়ক সংস্কার",
      eventDateIso: "2026-03-10",
      village: "রায়কোট দক্ষিণ",
      ward: 3,
      category: "রাস্তা ও যোগাযোগ",
      eventType: "DEVELOPMENT",
      budgetBdt: 250000,
      status: "ONGOING",
      sourceRef: "ইউপি রেজুলেশন নং ১২",
      verificationStatus: "VERIFIED",
      published: true,
      archived: false,
      createdByUid: ADMIN_UID,
      updatedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject ghost field
  await assertFails(
    adminDb.collection("activities").doc("act_ghost").set({
      title: "Ghost",
      description: "Testing extra field rejection",
      eventDateIso: "2026-03-10",
      village: "রায়কোট",
      ward: 1,
      category: "শিক্ষা",
      eventType: "SERVICE",
      budgetBdt: 0,
      status: "PENDING",
      sourceRef: "Ref",
      verificationStatus: "PENDING_VERIFICATION",
      published: true,
      archived: false,
      ghostField: true,
      createdByUid: ADMIN_UID,
      updatedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    adminDb.collection("activities").doc("act_1").update({
      status: "COMPLETED",
      updatedByUid: ADMIN_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    adminDb.collection("activities").doc("act_1").update({
      status: "ONGOING",
      updatedByUid: ADMIN_UID,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Public resident can atomically submit private application + status, while PII remains strictly private", async () => {
  const past = new Date(Date.now() - 2000);
  const trackingId = "RK-2026-100201";
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const batch = unauthDb.batch();
  batch.set(unauthDb.collection("applications_private").doc(trackingId), {
    trackingNumber: trackingId,
    applicantName: "মোঃ করিম",
    mobileNumber: "01712345678",
    village: "রায়কোট দক্ষিণ",
    ward: 4,
    category: "রাস্তা ও যোগাযোগ",
    subject: "কালভার্ট সংস্কার আবেদন",
    description: "আমাদের ওয়ার্ডে একটি কালভার্ট মেরামত করা প্রয়োজন।",
    status: "RECEIVED",
    adminNote: "",
    publicNote: "",
    verificationHash: SAMPLE_HASH,
    submittedByUid: "public_resident",
    createdAt: past,
    updatedAt: past,
  });
  batch.set(unauthDb.collection("application_status").doc(trackingId), {
    trackingNumber: trackingId,
    ward: 4,
    category: "রাস্তা ও যোগাযোগ",
    status: "RECEIVED",
    publicNote: "",
    verificationHash: SAMPLE_HASH,
    createdAt: past,
    updatedAt: past,
  });
  await assertSucceeds(batch.commit());

  // Public CANNOT read or list private PII
  await assertFails(unauthDb.collection("applications_private").doc(trackingId).get());
  await assertFails(unauthDb.collection("applications_private").get());

  // Public CAN get single PII-free tracking status, CANNOT list all statuses
  await assertSucceeds(unauthDb.collection("application_status").doc(trackingId).get());
  await assertFails(unauthDb.collection("application_status").get());

  // Super Admin CAN read private app and update status
  const adminDb = adminContext().firestore();
  await assertSucceeds(adminDb.collection("applications_private").doc(trackingId).get());
  await assertSucceeds(adminDb.collection("applications_private").doc(trackingId).update({
    status: "UNDER_REVIEW",
    adminNote: "যাচাই চলছে",
    publicNote: "আবেদনটি পর্যালোচনার অধীনে রয়েছে।",
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("RBAC isolation: Editor cannot manage staff_roles or read audit_logs; Reviewer cannot edit activities", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("staff_roles").doc(EDITOR_UID).set({
      email: "editor@example.com",
      displayName: "Editor User",
      role: "EDITOR",
      assignedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("staff_roles").doc(REVIEWER_UID).set({
      email: "reviewer@example.com",
      displayName: "Reviewer User",
      role: "REVIEWER",
      assignedByUid: ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    });
  });

  const editorDb = testEnv.authenticatedContext(EDITOR_UID).firestore();
  const reviewerDb = testEnv.authenticatedContext(REVIEWER_UID).firestore();
  const citizenDb = testEnv.authenticatedContext(PUBLIC_UID).firestore();

  // Editor cannot self-escalate or read audit logs
  await assertFails(editorDb.collection("staff_roles").doc(EDITOR_UID).update({
    role: "SUPER_ADMIN",
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(editorDb.collection("audit_logs").get());

  // Editor can create audit log entry for own UID
  await assertSucceeds(editorDb.collection("audit_logs").doc("log_1").set({
    actorUid: EDITOR_UID,
    actorEmail: "editor@example.com",
    actorRole: "EDITOR",
    action: "CREATE_ACTIVITY",
    targetCollection: "activities",
    targetId: "act_1",
    summary: "নতুন কার্যক্রম যুক্ত করা হয়েছে",
    createdAt: new Date(Date.now() - 500),
  }));

  // Audit logs are immutable
  const adminDb = adminContext().firestore();
  await assertFails(adminDb.collection("audit_logs").doc("log_1").delete());
  await assertSucceeds(adminDb.collection("audit_logs").get());

  // Reviewer can list private applications, cannot create activities
  await assertSucceeds(reviewerDb.collection("applications_private").get());
  await assertFails(reviewerDb.collection("activities").doc("act_rev").set({
    title: "অনুমতি ছাড়া",
    description: "রিভিউয়ার কার্যক্রম তৈরি করতে পারবেন না",
    eventDateIso: "2026-03-01",
    village: "রায়কোট",
    ward: 1,
    category: "শিক্ষা",
    eventType: "DEVELOPMENT",
    budgetBdt: 0,
    status: "PENDING",
    sourceRef: "Ref",
    verificationStatus: "PENDING_VERIFICATION",
    published: true,
    archived: false,
    createdByUid: REVIEWER_UID,
    updatedByUid: REVIEWER_UID,
    createdAt: past,
    updatedAt: past,
  }));

  // Ordinary signed-in citizen cannot read private applications
  await assertFails(citizenDb.collection("applications_private").get());
});
