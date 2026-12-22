const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_UID = "student_elif";
const PARENT_UID = "parent_ayse";
const TEACHER_UID = "teacher_selin";
const MANAGER_UID = "manager_murat";
const STRANGER_UID = "stranger_999";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated user cannot read or write profiles or private questions", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(STUDENT_UID).get());
  await assertFails(unauth.collection("users").doc(STUDENT_UID).collection("privateQuestions").get());
  await assertFails(unauth.collection("examSummaries").get());
});

test("Student can create profile and strictly own privateQuestions; parent/teacher/manager denied", async () => {
  const now = new Date(Date.now() - 1000);
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const managerDb = testEnv.authenticatedContext(MANAGER_UID).firestore();

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).set({
      userId: STUDENT_UID,
      displayName: "Elif Yilmaz",
      email: "elif@example.com",
      role: "STUDENT",
      gradeLevel: 12,
      gradeStage: "HIGH_SCHOOL",
      linkCode: "FR84K29M",
      parentIds: [PARENT_UID],
      linkedStudentIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student saves private Gemini question analysis
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).collection("privateQuestions").doc("q1").set({
      userId: STUDENT_UID,
      subject: "Matematik",
      topic: "Hiz Problemleri",
      studentWrongAnswer: "C",
      attachmentNames: ["soru1.jpg"],
      attachmentCount: 1,
      correctAnswer: "B",
      errorType: "Dikkat Hatasi",
      solutionSummary: "Zit yonde hizlar toplanir.",
      explanation: "120 km/sa",
      studyRecommendations: ["Tekrar yap"],
      demoAnalysis: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Strict privacy: parent, teacher, and manager CANNOT read privateQuestions
  await assertFails(parentDb.collection("users").doc(STUDENT_UID).collection("privateQuestions").doc("q1").get());
  await assertFails(teacherDb.collection("users").doc(STUDENT_UID).collection("privateQuestions").doc("q1").get());
  await assertFails(managerDb.collection("users").doc(STUDENT_UID).collection("privateQuestions").doc("q1").get());
  await assertFails(parentDb.collection("users").doc(STUDENT_UID).collection("privateQuestions").get());
});

test("Exam summaries readable by student, linked parent, assigned teacher, manager; denied to stranger", async () => {
  const now = new Date(Date.now() - 1000);
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  await assertSucceeds(
    studentDb.collection("examSummaries").doc("exam1").set({
      studentId: STUDENT_UID,
      studentName: "Elif Yilmaz",
      publisher: "Ozdebir",
      bookletName: "TG-1",
      examDate: "15.10.2026",
      examType: "TYT",
      totalNet: 85.25,
      totalCorrect: 90,
      totalWrong: 19,
      totalBlank: 11,
      subjectResults: [],
      parentIds: [PARENT_UID],
      teacherIds: [TEACHER_UID],
      managerId: MANAGER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(studentDb.collection("examSummaries").where("studentId", "==", STUDENT_UID).get());
  await assertSucceeds(parentDb.collection("examSummaries").where("parentIds", "array-contains", PARENT_UID).get());
  await assertSucceeds(teacherDb.collection("examSummaries").where("teacherIds", "array-contains", TEACHER_UID).get());

  // Stranger & unfiltered queries must fail
  await assertFails(strangerDb.collection("examSummaries").doc("exam1").get());
  await assertFails(strangerDb.collection("examSummaries").get());
});

test("Shadow update & timestamp bounds enforced", async () => {
  const past = new Date(Date.now() - 2000);
  const future = new Date(Date.now() + 120000);
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();

  // Future timestamp rejected
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).collection("resourceBooks").doc("b1").set({
      userId: STUDENT_UID,
      title: "3D Mat",
      publisher: "3D",
      subject: "Matematik",
      totalTests: 20,
      completedTests: 1,
      totalQuestions: 400,
      solvedQuestions: 20,
      createdAt: future,
      updatedAt: future,
    })
  );

  // Unexpected @DocumentId `id` field rejected
  await assertFails(
    studentDb.collection("users").doc(STUDENT_UID).collection("resourceBooks").doc("b2").set({
      id: "b2",
      userId: STUDENT_UID,
      title: "3D Mat",
      publisher: "3D",
      subject: "Matematik",
      totalTests: 20,
      completedTests: 1,
      totalQuestions: 400,
      solvedQuestions: 20,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("LinkCode allows direct get but denies list scraping", async () => {
  const now = new Date(Date.now() - 1000);
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();

  await assertSucceeds(
    studentDb.collection("linkCodes").doc("FR84K29M").set({
      studentId: STUDENT_UID,
      studentName: "Elif Yilmaz",
      gradeLevel: 12,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(parentDb.collection("linkCodes").doc("FR84K29M").get());
  await assertFails(parentDb.collection("linkCodes").get());
});

test("Hardened rules block summary squatting, multi-UID parent injection, and unrelated bulk exam injection", async () => {
  const now = new Date(Date.now() - 1000);
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  // Stranger cannot pre-create/squat student's summary
  await assertFails(
    strangerDb.collection("studentSummaries").doc(STUDENT_UID).set({
      studentId: STUDENT_UID,
      displayName: "Fake",
      gradeLevel: 12,
      gradeStage: "HIGH_SCHOOL",
      averageNet: 0,
      lastExamNet: 0,
      lastExamName: "",
      classRank: 0,
      courseRank: 0,
      generalEvaluation: "",
      managerId: STRANGER_UID,
      parentIds: [],
      teacherIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student creates own summary
  await assertSucceeds(
    studentDb.collection("studentSummaries").doc(STUDENT_UID).set({
      studentId: STUDENT_UID,
      displayName: "Elif Yilmaz",
      gradeLevel: 12,
      gradeStage: "HIGH_SCHOOL",
      averageNet: 0,
      lastExamNet: 0,
      lastExamName: "",
      classRank: 0,
      courseRank: 0,
      generalEvaluation: "",
      parentIds: [],
      teacherIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Parent cannot inject a third-party UID alongside their own
  await assertFails(
    parentDb.collection("studentSummaries").doc(STUDENT_UID).update({
      parentIds: [PARENT_UID, STRANGER_UID],
      updatedAt: now,
    })
  );

  // Parent can add only their own UID
  await assertSucceeds(
    parentDb.collection("studentSummaries").doc(STUDENT_UID).update({
      parentIds: [PARENT_UID],
      updatedAt: now,
    })
  );

  // Unrelated manager cannot inject an examSummary for a student not in their course
  await assertFails(
    strangerDb.collection("examSummaries").doc("fake_exam").set({
      studentId: STUDENT_UID,
      studentName: "Elif Yilmaz",
      publisher: "Fake",
      bookletName: "Fake",
      examDate: "01.01.2026",
      examType: "TYT",
      totalNet: 100,
      totalCorrect: 100,
      totalWrong: 0,
      totalBlank: 0,
      subjectResults: [],
      parentIds: [],
      teacherIds: [],
      managerId: STRANGER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
});

