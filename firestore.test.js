const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_dheeraj_sir";
const OWNER_EMAIL = "seemamukati06@gmail.com";
const TEACHER_UID = "teacher_amit_01";
const STUDENT_A_UID = "student_rahul_10";
const STUDENT_B_UID = "student_priya_09";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const pastDate = () => new Date(Date.now() - 2000);
const hash64 = "a".repeat(64);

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

function ownerDb() {
  return testEnv
    .authenticatedContext(OWNER_UID, { email: OWNER_EMAIL, email_verified: true })
    .firestore();
}

test("Unauthenticated users cannot read or write protected collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("students").get());
  await assertFails(unauth.collection("notes").get());
  await assertFails(unauth.collection("notices").get());
  await assertFails(unauth.collection("credential_claims").doc("rahul").get());
  await assertFails(
    unauth.collection("students").doc("st_1").set({
      fullName: "Hacker",
      fatherName: "None",
      username: "hacker",
      className: "10th",
      batchName: "Morning",
      batchTiming: "7:00 AM",
      accountStatus: "ACTIVE",
      mustChangePassword: true,
      linkedUid: "",
      createdBy: "none",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Email spoofing with email_verified=false is rejected", async () => {
  const spoofedOwner = testEnv
    .authenticatedContext("spoof_uid", { email: OWNER_EMAIL, email_verified: false })
    .firestore();
  await assertFails(spoofedOwner.collection("students").get());
  await assertFails(
    spoofedOwner.collection("app_settings").doc("coaching_profile").set({
      coachingName: "Hacked",
      shortName: "HCK",
      tagline: "None",
      tickerHeadline: "None",
      reminderOffsets: [60, 30, 10],
      allowStudentPhotoEdit: false,
      whatsappConfigured: false,
      updatedBy: "spoof_uid",
      updatedAt: pastDate(),
    })
  );
});

test("Owner creates student, credential claim, and rejects ghost fields / id field", async () => {
  const db = ownerDb();
  const now = pastDate();

  await assertSucceeds(
    db.collection("students").doc("st_rahul").set({
      fullName: "Rahul Sharma",
      fatherName: "Suresh Sharma",
      username: "rahul",
      schoolName: "DSC Public School",
      className: "10th",
      batchName: "Morning Batch",
      batchTiming: "7:00 AM - 8:30 AM",
      accountStatus: "ACTIVE",
      mustChangePassword: true,
      linkedUid: "",
      createdBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    db.collection("credential_claims").doc("rahul").set({
      username: "rahul",
      studentId: "st_rahul",
      passwordHash: hash64,
      passwordSalt: "salt12345678",
      claimedByUid: "",
      accountStatus: "ACTIVE",
      mustChangePassword: true,
      createdBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field / @DocumentId "id" field
  await assertFails(
    db.collection("students").doc("st_ghost").set({
      id: "st_ghost",
      fullName: "Ghost Student",
      fatherName: "Father",
      username: "ghost",
      className: "10th",
      batchName: "Morning",
      batchTiming: "7:00 AM",
      accountStatus: "ACTIVE",
      mustChangePassword: true,
      linkedUid: "",
      createdBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp
  await assertFails(
    db.collection("students").doc("st_future").set({
      fullName: "Future Student",
      fatherName: "Father",
      username: "future",
      className: "10th",
      batchName: "Morning",
      batchTiming: "7:00 AM",
      accountStatus: "ACTIVE",
      mustChangePassword: true,
      linkedUid: "",
      createdBy: OWNER_UID,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );
});

test("Student claims account once, cannot edit official profile fields, and cannot access another student", async () => {
  const now = pastDate();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("students").doc("st_rahul").set({
      fullName: "Rahul Sharma",
      fatherName: "Suresh Sharma",
      username: "rahul",
      className: "10th",
      batchName: "Morning Batch",
      batchTiming: "7:00 AM - 8:30 AM",
      accountStatus: "ACTIVE",
      mustChangePassword: true,
      linkedUid: "",
      createdBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("students").doc("st_priya").set({
      fullName: "Priya Patel",
      fatherName: "Mahesh Patel",
      username: "priya",
      className: "9th",
      batchName: "Evening Batch",
      batchTiming: "5:00 PM - 6:30 PM",
      accountStatus: "ACTIVE",
      mustChangePassword: false,
      linkedUid: STUDENT_B_UID,
      createdBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("credential_claims").doc("rahul").set({
      username: "rahul",
      studentId: "st_rahul",
      passwordHash: hash64,
      passwordSalt: "salt12345678",
      claimedByUid: "",
      accountStatus: "ACTIVE",
      mustChangePassword: true,
      createdBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    });
  });

  const rahulDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();

  // Cannot list credential_claims
  await assertFails(rahulDb.collection("credential_claims").get());

  // Can look up exact unclaimed username and claim it
  await assertSucceeds(rahulDb.collection("credential_claims").doc("rahul").get());
  await assertSucceeds(
    rahulDb.collection("credential_claims").doc("rahul").update({
      claimedByUid: STUDENT_A_UID,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    rahulDb.collection("students").doc("st_rahul").update({
      linkedUid: STUDENT_A_UID,
      updatedAt: pastDate(),
    })
  );
  await assertSucceeds(
    rahulDb.collection("users").doc(STUDENT_A_UID).set({
      uid: STUDENT_A_UID,
      role: "STUDENT",
      studentId: "st_rahul",
      username: "rahul",
      displayName: "Rahul Sharma",
      className: "10th",
      batchName: "Morning Batch",
      accountStatus: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student CANNOT self-promote to ADMIN
  await assertFails(
    rahulDb.collection("users").doc(STUDENT_A_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(),
    })
  );

  // Student CANNOT edit fatherName, fullName, className, or batchTiming
  await assertFails(
    rahulDb.collection("students").doc("st_rahul").update({
      fatherName: "Changed Father",
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    rahulDb.collection("students").doc("st_rahul").update({
      batchTiming: "9:00 AM",
      updatedAt: pastDate(),
    })
  );

  // Student can read own profile via filtered query, CANNOT read Priya's profile
  await assertSucceeds(rahulDb.collection("students").where("linkedUid", "==", STUDENT_A_UID).get());
  await assertFails(rahulDb.collection("students").doc("st_priya").get());
  await assertFails(rahulDb.collection("students").get());
});

test("Class-scoped content isolation: 10th student reads 10th & ALL notes/timings, blocked from 9th", async () => {
  const now = pastDate();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(STUDENT_A_UID).set({
      uid: STUDENT_A_UID,
      role: "STUDENT",
      studentId: "st_rahul",
      username: "rahul",
      displayName: "Rahul Sharma",
      className: "10th",
      batchName: "Morning Batch",
      accountStatus: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("notes").doc("note_10").set({
      title: "Quadratic Equations",
      subject: "Maths",
      targetClass: "10th",
      targetBatch: "Morning Batch",
      chapter: "Ch 4",
      fileUrl: "https://example.com/q.pdf",
      fileType: "PDF",
      createdBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("notes").doc("note_9").set({
      title: "Polynomials",
      subject: "Maths",
      targetClass: "9th",
      targetBatch: "Evening Batch",
      chapter: "Ch 2",
      fileUrl: "https://example.com/p.pdf",
      fileType: "PDF",
      createdBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("notices").doc("notice_all").set({
      title: "Holiday Tomorrow",
      description: "Coaching closed tomorrow",
      noticeType: "Holiday Notice",
      priority: "URGENT",
      targetClass: "ALL",
      targetBatch: "ALL",
      showInTicker: true,
      archived: false,
      createdBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    });
  });

  const rahulDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  await assertSucceeds(rahulDb.collection("notes").where("targetClass", "in", ["ALL", "10th"]).get());
  await assertSucceeds(rahulDb.collection("notices").where("targetClass", "in", ["ALL", "10th"]).get());
  await assertFails(rahulDb.collection("notes").doc("note_9").get());
  await assertFails(rahulDb.collection("notes").where("targetClass", "==", "9th").get());
  await assertFails(rahulDb.collection("notes").get());
});

test("Teacher permissions enforced and teacher cannot promote self or modify own permissions", async () => {
  const now = pastDate();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("teachers").doc(TEACHER_UID).set({
      uid: TEACHER_UID,
      fullName: "Amit Sir",
      email: "amit@dsc.edu",
      subject: "Physics",
      assignedClasses: ["10th"],
      assignedBatches: ["Morning Batch"],
      permissions: ["UPLOAD_NOTES", "MANAGE_ATTENDANCE"],
      status: "ACTIVE",
      createdBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    });
  });

  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();

  // Teacher can upload notes (permitted)
  await assertSucceeds(
    teacherDb.collection("notes").doc("note_phy").set({
      title: "Light Reflection",
      subject: "Physics",
      targetClass: "10th",
      targetBatch: "Morning Batch",
      chapter: "Optics",
      fileUrl: "https://example.com/optics.pdf",
      fileType: "PDF",
      createdBy: TEACHER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Teacher CANNOT delete students (not in permissions)
  await assertFails(teacherDb.collection("students").doc("st_rahul").delete());

  // Teacher CANNOT edit own permissions or add self to admins
  await assertFails(
    teacherDb.collection("teachers").doc(TEACHER_UID).update({
      permissions: ["ADD_STUDENTS", "DELETE_STUDENTS"],
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    teacherDb.collection("admins").doc(TEACHER_UID).set({
      uid: TEACHER_UID,
      email: "amit@dsc.edu",
      displayName: "Amit Sir",
      createdAt: now,
    })
  );
});

test("Live class comments, student photos, and attendance enforce strict student isolation", async () => {
  const now = pastDate();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(STUDENT_A_UID).set({
      uid: STUDENT_A_UID,
      role: "STUDENT",
      studentId: "st_rahul",
      username: "rahul",
      displayName: "Rahul Sharma",
      className: "10th",
      batchName: "Morning Batch",
      accountStatus: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("live_classes").doc("live_1").set({
      title: "Maths Revision Live",
      targetClass: "10th",
      targetBatch: "Morning Batch",
      teacherName: "Dheeraj Sir",
      scheduledDate: "2026-12-06",
      startTime: "7:00 AM",
      streamUrl: "https://meet.google.com/abc-defg-hij",
      status: "LIVE_NOW",
      commentsEnabled: true,
      createdBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("live_classes").doc("live_1").collection("comments").doc("c_other").set({
      liveClassId: "live_1",
      authorUid: STUDENT_B_UID,
      authorName: "Priya",
      authorRole: "STUDENT",
      message: "Hello Sir",
      pinned: false,
      createdAt: now,
    });
    await db.collection("student_photos").doc("st_rahul").set({
      studentId: "st_rahul",
      linkedUid: STUDENT_A_UID,
      photoBase64: "dGVzdA==",
      updatedBy: OWNER_UID,
      updatedAt: now,
    });
    await db.collection("student_photos").doc("st_priya").set({
      studentId: "st_priya",
      linkedUid: STUDENT_B_UID,
      photoBase64: "dGVzdA==",
      updatedBy: OWNER_UID,
      updatedAt: now,
    });
    await db.collection("attendance").doc("2026-12-05_st_rahul").set({
      studentId: "st_rahul",
      studentName: "Rahul Sharma",
      linkedUid: STUDENT_A_UID,
      className: "10th",
      batchName: "Morning Batch",
      dateKey: "2026-12-05",
      status: "PRESENT",
      markedBy: OWNER_UID,
      createdAt: now,
      updatedAt: now,
    });
  });

  const rahulDb = testEnv.authenticatedContext(STUDENT_A_UID).firestore();
  const dbOwner = ownerDb();

  // Student can post unpinned comment, cannot pin or delete another student's comment
  await assertSucceeds(
    rahulDb.collection("live_classes").doc("live_1").collection("comments").doc("c_rahul").set({
      liveClassId: "live_1",
      authorUid: STUDENT_A_UID,
      authorName: "Rahul Sharma",
      authorRole: "STUDENT",
      message: "Sir please explain Q3",
      pinned: false,
      createdAt: now,
    })
  );
  await assertFails(
    rahulDb.collection("live_classes").doc("live_1").collection("comments").doc("c_other").delete()
  );
  await assertSucceeds(
    dbOwner.collection("live_classes").doc("live_1").collection("comments").doc("c_other").update({
      pinned: true,
    })
  );

  // Photo isolation: student reads own photo, cannot overwrite own photo or read another's
  await assertSucceeds(rahulDb.collection("student_photos").doc("st_rahul").get());
  await assertFails(rahulDb.collection("student_photos").doc("st_priya").get());
  await assertFails(
    rahulDb.collection("student_photos").doc("st_rahul").update({
      photoBase64: "aGFjaw==",
      updatedAt: pastDate(),
    })
  );

  // Attendance isolation: student reads own attendance via filtered query
  await assertSucceeds(rahulDb.collection("attendance").where("linkedUid", "==", STUDENT_A_UID).get());
  await assertFails(rahulDb.collection("attendance").get());
});

