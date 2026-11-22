const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SUPER_ADMIN_UID = "super_admin_uid_001";
const SUPER_ADMIN_EMAIL = "echo.cloud76@gmail.com";
const STAFF_UID = "staff_uid_002";
const STAFF_EMAIL = "staff.member@institute.edu";
const STAFF_DOC_ID = "staff_member_institute_edu";
const ALICE_UID = "alice_uid_123";
const ALICE_EMAIL = "alice@institute.edu";
const BOB_UID = "bob_uid_456";
const BOB_EMAIL = "bob@institute.edu";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

function superAdminDb() {
  return testEnv
    .authenticatedContext(SUPER_ADMIN_UID, {
      email: SUPER_ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function staffDb() {
  return testEnv
    .authenticatedContext(STAFF_UID, {
      email: STAFF_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function studentDb(uid, email, verified = true) {
  return testEnv
    .authenticatedContext(uid, {
      email,
      email_verified: verified,
    })
    .firestore();
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc("u1").get());
  await assertFails(unauth.collection("staff").get());
  await assertFails(unauth.collection("students").get());
  await assertFails(unauth.collection("courses").get());
  await assertFails(unauth.collection("activity_logs").get());
  await assertFails(unauth.collection("test_questions").get());
  await assertFails(unauth.collection("test_results").get());
  await assertFails(unauth.collection("app_updates").doc("latest").get());
});

test("Email spoofing with unverified Super Admin email is rejected", async () => {
  const spoofed = studentDb("spoof_uid", SUPER_ADMIN_EMAIL, false);
  await assertFails(
    spoofed.collection("courses").doc("c1").set({
      title: "Python Bootcamp",
      code: "PY-101",
      category: "Programming",
      instructor: "Prof. Rao",
      description: "Core Python",
      enrolledEmails: [],
      materialCount: 0,
      practiceQuestionCount: 0,
      finalQuestionCount: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Super Admin creates staff, students, courses, MCQ questions, and manages licenses", async () => {
  const admin = superAdminDb();
  const past = new Date(Date.now() - 5000);
  const futureExpiry = Date.now() + 60 * 24 * 60 * 60 * 1000;

  await assertSucceeds(
    admin.collection("staff").doc(STAFF_DOC_ID).set({
      fullName: "Prof. Arjun Kapoor",
      email: STAFF_EMAIL,
      department: "Computer Science",
      designation: "Senior Lecturer",
      active: true,
      createdBy: SUPER_ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    admin.collection("courses").doc("course_java").set({
      title: "Java & Android Engineering",
      code: "CS-204",
      category: "Mobile Dev",
      instructor: "Dr. Mehta",
      description: "Kotlin, Compose, and Firebase architecture",
      enrolledEmails: [ALICE_EMAIL],
      materialCount: 0,
      practiceQuestionCount: 0,
      finalQuestionCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    admin.collection("students").doc("stu_alice").set({
      fullName: "Alice Sharma",
      email: ALICE_EMAIL,
      phone: "+91 98765 43210",
      batchName: "Morning Batch A",
      enrollmentNumber: "CI-2026-101",
      assignedCourseIds: ["course_java"],
      licenseExpiryMillis: futureExpiry,
      active: true,
      profileCompleted: false,
      practiceTestEnabled: false,
      finalTestEnabled: false,
      practiceQuestionLimit: 0,
      practiceTimeLimitMinutes: 0,
      finalQuestionLimit: 0,
      finalTimeLimitMinutes: 0,
      passingScorePercent: 60,
      practiceAllowMultiple: false,
      practiceAttemptsUsed: 0,
      finalAttemptsUsed: 0,
      reexamEnabled: false,
      reexamAttemptsUsed: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    admin.collection("students").doc("stu_alice").update({
      licenseExpiryMillis: futureExpiry + 30 * 24 * 60 * 60 * 1000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Staff can add test questions, grant exam permission, view test results, and deactivate students — but restrictions block uploading files, creating students/courses, or modifying licenses", async () => {
  const past = new Date(Date.now() - 10000);
  const futureExpiry = Date.now() + 30 * 24 * 60 * 60 * 1000;

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("staff").doc(STAFF_DOC_ID).set({
      fullName: "Prof. Arjun Kapoor",
      email: STAFF_EMAIL,
      department: "CS",
      designation: "Lecturer",
      active: true,
      createdBy: SUPER_ADMIN_UID,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("courses").doc("course_1").set({
      title: "Data Structures",
      code: "CS-101",
      category: "CS",
      instructor: "Prof. Kapoor",
      description: "Trees and Graphs",
      enrolledEmails: [ALICE_EMAIL],
      materialCount: 0,
      practiceQuestionCount: 0,
      finalQuestionCount: 0,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("students").doc("stu_alice").set({
      fullName: "Alice Sharma",
      email: ALICE_EMAIL,
      phone: "1234567890",
      batchName: "Batch A",
      enrollmentNumber: "CI-001",
      assignedCourseIds: ["course_1"],
      licenseExpiryMillis: futureExpiry,
      active: true,
      profileCompleted: true,
      practiceTestEnabled: false,
      finalTestEnabled: false,
      practiceQuestionLimit: 0,
      practiceTimeLimitMinutes: 0,
      finalQuestionLimit: 0,
      finalTimeLimitMinutes: 0,
      passingScorePercent: 60,
      practiceAllowMultiple: false,
      practiceAttemptsUsed: 0,
      finalAttemptsUsed: 0,
      reexamEnabled: false,
      reexamAttemptsUsed: 0,
      createdAt: past,
      updatedAt: past,
    });
  });

  const staff = staffDb();

  // Allowed: Staff adds Practice & Final shared MCQ questions, toggles inclusion, and updates course question count
  await assertSucceeds(
    staff.collection("test_questions").doc("q_1").set({
      courseId: "course_1",
      courseCode: "CS-101",
      testMode: "PRACTICE",
      includeInPractice: true,
      includeInFinal: true,
      questionText: "Which data structure uses LIFO order?",
      options: ["Queue", "Stack", "Linked List", "Tree"],
      correctOptionIndex: 1,
      enrolledEmails: [ALICE_EMAIL],
      createdByUid: STAFF_UID,
      createdByName: "Prof. Arjun Kapoor",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    staff.collection("test_questions").doc("q_1").update({
      includeInFinal: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    staff.collection("courses").doc("course_1").update({
      practiceQuestionCount: 1,
      finalQuestionCount: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Allowed: Super Admin uploads material with Main Folder & Subfolder, and Staff CAN read it
  const admin = superAdminDb();
  await assertSucceeds(
    admin.collection("courses").doc("course_1").collection("materials").doc("mat_notes_1").set({
      courseId: "course_1",
      title: "Unit 1 PDF Notes",
      fileName: "unit1.pdf",
      fileType: "PDF",
      mimeType: "application/pdf",
      fileSizeBytes: 1024000,
      driveFileId: "drive_pdf_1",
      downloadUrl: "https://drive.google.com/file/d/drive_pdf_1/view",
      mainFolderName: "CS-101",
      subFolderName: "Notes",
      enrolledEmails: [ALICE_EMAIL],
      uploadedBy: SUPER_ADMIN_UID,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    staff.collection("courses").doc("course_1").collection("materials").get()
  );

  // Allowed: Staff grants Practice (1-time / multiple) & Final & Reexam permissions with Qty & Time Limit and reads test results
  await assertSucceeds(
    staff.collection("students").doc("stu_alice").update({
      practiceTestEnabled: true,
      finalTestEnabled: true,
      practiceAllowMultiple: true,
      reexamEnabled: true,
      practiceQuestionLimit: 10,
      practiceTimeLimitMinutes: 15,
      finalQuestionLimit: 25,
      finalTimeLimitMinutes: 45,
      passingScorePercent: 70,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    staff.collection("students").doc("stu_alice").update({
      practiceQuestionLimit: -1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(staff.collection("test_results").get());

  // Allowed: Staff deactivates student
  await assertSucceeds(
    staff.collection("students").doc("stu_alice").update({
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // RESTRICTED: Staff CANNOT upload files or modify materialCount
  await assertFails(
    staff.collection("courses").doc("course_1").collection("materials").doc("mat_ppt_1").set({
      courseId: "course_1",
      title: "Lecture 1 Slides",
      fileName: "lecture1.pptx",
      fileType: "PPT",
      mimeType: "application/vnd.openxmlformats-officedocument.presentationml.presentation",
      fileSizeBytes: 512000,
      driveFileId: "drive_id_1",
      downloadUrl: "https://drive.google.com/file/d/drive_id_1/view",
      enrolledEmails: [ALICE_EMAIL],
      uploadedBy: STAFF_UID,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    staff.collection("courses").doc("course_1").update({
      materialCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // RESTRICTED: Staff CANNOT create students, modify licenses, re-activate students, create courses, or delete students
  await assertFails(
    staff.collection("students").doc("stu_new").set({
      fullName: "Unauthorized Student",
      email: "new@institute.edu",
      phone: "000",
      batchName: "Batch A",
      enrollmentNumber: "CI-999",
      assignedCourseIds: [],
      licenseExpiryMillis: futureExpiry,
      active: true,
      profileCompleted: false,
      practiceTestEnabled: false,
      finalTestEnabled: false,
      practiceQuestionLimit: 0,
      practiceTimeLimitMinutes: 0,
      finalQuestionLimit: 0,
      finalTimeLimitMinutes: 0,
      passingScorePercent: 60,
      practiceAllowMultiple: false,
      practiceAttemptsUsed: 0,
      finalAttemptsUsed: 0,
      reexamEnabled: false,
      reexamAttemptsUsed: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    staff.collection("students").doc("stu_alice").update({
      licenseExpiryMillis: futureExpiry + 90 * 24 * 60 * 60 * 1000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    staff.collection("students").doc("stu_alice").update({
      active: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    staff.collection("courses").doc("course_new").set({
      title: "Illegal Course",
      code: "NO-101",
      category: "CS",
      instructor: "Staff",
      description: "",
      enrolledEmails: [],
      materialCount: 0,
      practiceQuestionCount: 0,
      finalQuestionCount: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(staff.collection("students").doc("stu_alice").delete());
});

test("Student completes setup, cannot submit test without Staff/Admin permission, submits after permission granted, and CANNOT read test_results", async () => {
  const past = new Date(Date.now() - 10000);
  const futureExpiry = Date.now() + 30 * 24 * 60 * 60 * 1000;

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("students").doc("stu_alice").set({
      fullName: "Alice Sharma",
      email: ALICE_EMAIL,
      phone: "1234567890",
      batchName: "Batch A",
      enrollmentNumber: "CI-001",
      assignedCourseIds: ["course_1"],
      licenseExpiryMillis: futureExpiry,
      active: true,
      profileCompleted: false,
      practiceTestEnabled: false,
      finalTestEnabled: false,
      practiceQuestionLimit: 0,
      practiceTimeLimitMinutes: 0,
      finalQuestionLimit: 0,
      finalTimeLimitMinutes: 0,
      passingScorePercent: 60,
      practiceAllowMultiple: false,
      practiceAttemptsUsed: 0,
      finalAttemptsUsed: 0,
      reexamEnabled: false,
      reexamAttemptsUsed: 0,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("courses").doc("course_1").set({
      title: "Data Structures",
      code: "CS-101",
      category: "CS",
      instructor: "Prof. Nair",
      description: "Arrays, Trees, Graphs",
      enrolledEmails: [ALICE_EMAIL],
      materialCount: 1,
      practiceQuestionCount: 1,
      finalQuestionCount: 1,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("test_questions").doc("q_final_1").set({
      courseId: "course_1",
      courseCode: "CS-101",
      testMode: "FINAL",
      questionText: "Time complexity of binary search?",
      options: ["O(n)", "O(log n)", "O(n^2)", "O(1)"],
      correctOptionIndex: 1,
      enrolledEmails: [ALICE_EMAIL],
      createdByUid: SUPER_ADMIN_UID,
      createdByName: "Super Admin",
      createdAt: past,
      updatedAt: past,
    });
  });

  const alice = studentDb(ALICE_UID, ALICE_EMAIL, true);

  // Student completes 1st-time profile setup (cannot self-grant test permissions)
  await assertFails(
    alice.collection("students").doc("stu_alice").update({
      fullName: "Alice K. Sharma",
      phone: "+91 98765 00000",
      profileCompleted: true,
      finalTestEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    alice.collection("students").doc("stu_alice").update({
      fullName: "Alice K. Sharma",
      phone: "+91 98765 00000",
      profileCompleted: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Student CANNOT submit Final Exam before Staff/Admin permission is granted
  await assertFails(
    alice.collection("test_results").doc("res_1").set({
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Alice K. Sharma",
      studentEmail: ALICE_EMAIL,
      enrollmentNumber: "CI-001",
      courseId: "course_1",
      courseCode: "CS-101",
      courseTitle: "Data Structures",
      testMode: "FINAL",
      totalQuestions: 1,
      correctAnswers: 1,
      wrongAnswers: 0,
      unansweredCount: 0,
      scorePercent: 100,
      passingScorePercent: 60,
      passed: true,
      timedOut: false,
      autoValidated: true,
      questionReviews: ["OK|Time complexity of binary search?|O(log n)|O(log n)"],
      durationSeconds: 18,
      submittedAtMillis: Date.now() - 1000,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Admin grants Final Exam permission
  const admin = superAdminDb();
  await assertSucceeds(
    admin.collection("students").doc("stu_alice").update({
      finalTestEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Now Student CAN submit Final Exam result
  await assertSucceeds(
    alice.collection("test_results").doc("res_1").set({
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Alice K. Sharma",
      studentEmail: ALICE_EMAIL,
      enrollmentNumber: "CI-001",
      courseId: "course_1",
      courseCode: "CS-101",
      courseTitle: "Data Structures",
      testMode: "FINAL",
      totalQuestions: 1,
      correctAnswers: 1,
      wrongAnswers: 0,
      unansweredCount: 0,
      scorePercent: 100,
      passingScorePercent: 60,
      passed: true,
      timedOut: false,
      autoValidated: true,
      questionReviews: ["OK|Time complexity of binary search?|O(log n)|O(log n)"],
      durationSeconds: 18,
      submittedAtMillis: Date.now() - 1000,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Student CANNOT read test_results (Staff & Admin ONLY)
  await assertFails(alice.collection("test_results").get());
  await assertFails(alice.collection("test_results").doc("res_1").get());

  // Student CANNOT self-grant Reexamination or Practice multiple attempts
  await assertFails(
    alice.collection("students").doc("stu_alice").update({
      reexamEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    alice.collection("students").doc("stu_alice").update({
      practiceAllowMultiple: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Admin grants Reexamination after low score -> Student can submit REEXAM and record attempt cleanly
  await assertSucceeds(
    admin.collection("students").doc("stu_alice").update({
      reexamEnabled: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    alice.collection("test_results").doc("res_reexam_1").set({
      studentId: "stu_alice",
      studentUid: ALICE_UID,
      studentName: "Alice K. Sharma",
      studentEmail: ALICE_EMAIL,
      enrollmentNumber: "CI-001",
      courseId: "course_1",
      courseCode: "CS-101",
      courseTitle: "Data Structures",
      testMode: "REEXAM",
      totalQuestions: 1,
      correctAnswers: 1,
      wrongAnswers: 0,
      unansweredCount: 0,
      scorePercent: 100,
      passingScorePercent: 60,
      passed: true,
      timedOut: false,
      autoValidated: true,
      questionReviews: ["OK|Time complexity of binary search?|O(log n)|O(log n)"],
      durationSeconds: 12,
      submittedAtMillis: Date.now() - 1000,
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Student and Super Admin atomic batch test submissions (result doc + student attempt counter) succeed without 1000-expression rule exhaustion", async () => {
  const past = new Date(Date.now() - 10000);
  const futureExpiry = Date.now() + 30 * 24 * 60 * 60 * 1000;

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("students").doc("stu_alice").set({
      fullName: "Alice Sharma",
      email: ALICE_EMAIL,
      phone: "1234567890",
      batchName: "Batch A",
      enrollmentNumber: "CI-001",
      assignedCourseIds: ["course_1"],
      licenseExpiryMillis: futureExpiry,
      active: true,
      profileCompleted: true,
      practiceTestEnabled: true,
      finalTestEnabled: true,
      practiceQuestionLimit: 0,
      practiceTimeLimitMinutes: 0,
      finalQuestionLimit: 0,
      finalTimeLimitMinutes: 0,
      passingScorePercent: 60,
      practiceAllowMultiple: false,
      practiceAttemptsUsed: 0,
      finalAttemptsUsed: 0,
      reexamEnabled: false,
      reexamAttemptsUsed: 0,
      createdAt: past,
      updatedAt: past,
    });
    await db.collection("courses").doc("course_1").set({
      title: "Data Structures",
      code: "CS-101",
      category: "CS",
      instructor: "Prof. Nair",
      description: "Arrays, Trees, Graphs",
      enrolledEmails: [ALICE_EMAIL],
      materialCount: 1,
      practiceQuestionCount: 1,
      finalQuestionCount: 1,
      createdAt: past,
      updatedAt: past,
    });
  });

  const alice = studentDb(ALICE_UID, ALICE_EMAIL, true);
  const admin = superAdminDb();

  // 1. Student Alice completes 1-Time Practice Exam with atomic batch update
  const batch1 = alice.batch();
  batch1.set(alice.collection("test_results").doc("res_batch_p1"), {
    studentId: "stu_alice",
    studentUid: ALICE_UID,
    studentName: "Alice Sharma",
    studentEmail: ALICE_EMAIL,
    enrollmentNumber: "CI-001",
    courseId: "course_1",
    courseCode: "CS-101",
    courseTitle: "Data Structures",
    testMode: "PRACTICE",
    totalQuestions: 1,
    correctAnswers: 1,
    wrongAnswers: 0,
    unansweredCount: 0,
    scorePercent: 100,
    passingScorePercent: 60,
    passed: true,
    timedOut: false,
    autoValidated: true,
    questionReviews: ["OK|Q1|A|A"],
    durationSeconds: 15,
    submittedAtMillis: Date.now() - 1000,
    createdAt: new Date(Date.now() - 1000),
  });
  batch1.update(alice.collection("students").doc("stu_alice"), {
    practiceAttemptsUsed: 1,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batch1.commit());

  // 2. Blocked from taking 2nd practice when practiceAllowMultiple is false
  const batch2 = alice.batch();
  batch2.set(alice.collection("test_results").doc("res_batch_p2"), {
    studentId: "stu_alice",
    studentUid: ALICE_UID,
    studentName: "Alice Sharma",
    studentEmail: ALICE_EMAIL,
    enrollmentNumber: "CI-001",
    courseId: "course_1",
    courseCode: "CS-101",
    courseTitle: "Data Structures",
    testMode: "PRACTICE",
    totalQuestions: 1,
    correctAnswers: 1,
    wrongAnswers: 0,
    unansweredCount: 0,
    scorePercent: 100,
    passingScorePercent: 60,
    passed: true,
    timedOut: false,
    autoValidated: true,
    questionReviews: ["OK|Q1|A|A"],
    durationSeconds: 15,
    submittedAtMillis: Date.now() - 1000,
    createdAt: new Date(Date.now() - 1000),
  });
  batch2.update(alice.collection("students").doc("stu_alice"), {
    practiceAttemptsUsed: 2,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertFails(batch2.commit());

  // 3. Super Admin (echo.cloud76@gmail.com) can test submission
  const batchAdmin = admin.batch();
  batchAdmin.set(admin.collection("test_results").doc("res_batch_admin"), {
    studentId: "stu_alice",
    studentUid: SUPER_ADMIN_UID,
    studentName: "Echo Cloud",
    studentEmail: SUPER_ADMIN_EMAIL,
    enrollmentNumber: "ADM-01",
    courseId: "course_1",
    courseCode: "CS-101",
    courseTitle: "Data Structures",
    testMode: "PRACTICE",
    totalQuestions: 1,
    correctAnswers: 1,
    wrongAnswers: 0,
    unansweredCount: 0,
    scorePercent: 100,
    passingScorePercent: 60,
    passed: true,
    timedOut: false,
    autoValidated: true,
    questionReviews: ["OK|Q1|A|A"],
    durationSeconds: 10,
    submittedAtMillis: Date.now() - 1000,
    createdAt: new Date(Date.now() - 1000),
  });
  batchAdmin.update(admin.collection("students").doc("stu_alice"), {
    practiceAttemptsUsed: 2,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(batchAdmin.commit());
});

test("Super Admin launches app updates with HTTPS URLs; Staff and Students can read but cannot write app_updates", async () => {
  const admin = superAdminDb();
  const staff = staffDb();
  const alice = studentDb(ALICE_UID, ALICE_EMAIL, true);
  const past = new Date(Date.now() - 2000);

  // Reject non-HTTPS downloadUrl
  await assertFails(
    admin.collection("app_updates").doc("latest").set({
      versionCode: 2,
      versionName: "2.0",
      releaseTitle: "Bad URL Release",
      releaseNotes: "Should fail",
      downloadUrl: "http://insecure.example.com/app.apk",
      mandatory: false,
      active: true,
      publishedByUid: SUPER_ADMIN_UID,
      publishedByName: "Super Admin",
      publishedAtMillis: Date.now() - 1000,
      updatedAt: past,
    })
  );

  // Super Admin publishes valid HTTPS update release
  await assertSucceeds(
    admin.collection("app_updates").doc("latest").set({
      versionCode: 2,
      versionName: "2.0",
      releaseTitle: "Portal v2.0 Upgrade",
      releaseNotes: "- Faster exam loading\n- New dock navigation",
      downloadUrl: "https://play.google.com/store/apps/details?id=com.aistudio.learningportal.vxkmqr",
      mandatory: false,
      active: true,
      publishedByUid: SUPER_ADMIN_UID,
      publishedByName: "Super Admin",
      publishedAtMillis: Date.now() - 1000,
      updatedAt: past,
    })
  );

  // Staff & Student can read the update notification
  await assertSucceeds(staff.collection("app_updates").doc("latest").get());
  await assertSucceeds(alice.collection("app_updates").doc("latest").get());

  // Staff & Student CANNOT publish, modify, or delete updates
  await assertFails(
    staff.collection("app_updates").doc("latest").update({
      active: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    alice.collection("app_updates").doc("latest").set({
      versionCode: 99,
      versionName: "99.0",
      releaseTitle: "Spoofed",
      releaseNotes: "Spoofed",
      downloadUrl: "https://evil.example.com/fake",
      mandatory: true,
      active: true,
      publishedByUid: ALICE_UID,
      publishedByName: "Alice",
      publishedAtMillis: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(alice.collection("app_updates").doc("latest").delete());

  // Super Admin can pause / update the release
  await assertSucceeds(
    admin.collection("app_updates").doc("latest").update({
      active: false,
      publishedByUid: SUPER_ADMIN_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

