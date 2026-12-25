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

test("Chat threads and messages are strictly owner-only", async () => {
  const now = new Date(Date.now() - 1000);
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const parentDb = testEnv.authenticatedContext(PARENT_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).collection("chatThreads").doc("t1").set({
      userId: STUDENT_UID,
      title: "Türev Sorusu",
      preview: "Bir fonksiyonun türevini nasıl alırım?",
      messageCount: 2,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    studentDb
      .collection("users")
      .doc(STUDENT_UID)
      .collection("chatThreads")
      .doc("t1")
      .collection("messages")
      .doc("m1")
      .set({
        userId: STUDENT_UID,
        sender: "user",
        text: "Bu soruyu çözer misin?",
        attachmentNames: ["soru.jpg"],
        hasError: false,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertFails(parentDb.collection("users").doc(STUDENT_UID).collection("chatThreads").doc("t1").get());
  await assertFails(teacherDb.collection("users").doc(STUDENT_UID).collection("chatThreads").get());
  await assertFails(
    parentDb
      .collection("users")
      .doc(STUDENT_UID)
      .collection("chatThreads")
      .doc("t1")
      .collection("messages")
      .get()
  );
});

test("Notifications allow authenticated unread creation and strictly owner-only read/markRead", async () => {
  const now = new Date(Date.now() - 1000);
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();
  const managerDb = testEnv.authenticatedContext(MANAGER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  // Manager sends unread notification to student
  await assertSucceeds(
    managerDb.collection("users").doc(STUDENT_UID).collection("notifications").doc("n1").set({
      recipientId: STUDENT_UID,
      senderId: MANAGER_UID,
      senderName: "Murat Mudur",
      title: "Yeni Deneme Sonucu",
      body: "Özdebir TYT sonucunuz yayınlandı.",
      type: "EXAM",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cannot create pre-read or spoofed senderId
  await assertFails(
    managerDb.collection("users").doc(STUDENT_UID).collection("notifications").doc("n2").set({
      recipientId: STUDENT_UID,
      senderId: MANAGER_UID,
      senderName: "Murat",
      title: "Sahte",
      body: "Pre-read",
      type: "GENERAL",
      read: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    strangerDb.collection("users").doc(STUDENT_UID).collection("notifications").doc("n3").set({
      recipientId: STUDENT_UID,
      senderId: MANAGER_UID,
      senderName: "Spoof",
      title: "Spoof",
      body: "Spoofed sender",
      type: "GENERAL",
      read: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Only owner can read and mark read
  await assertFails(strangerDb.collection("users").doc(STUDENT_UID).collection("notifications").doc("n1").get());
  await assertSucceeds(studentDb.collection("users").doc(STUDENT_UID).collection("notifications").doc("n1").get());
  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_UID).collection("notifications").doc("n1").update({
      read: true,
      updatedAt: now,
    })
  );
});

test("Teacher join codes deny list scraping and allow teacher self-registration with valid course manager", async () => {
  const now = new Date(Date.now() - 1000);
  const managerDb = testEnv.authenticatedContext(MANAGER_UID).firestore();
  const teacherDb = testEnv.authenticatedContext(TEACHER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  await assertSucceeds(
    managerDb.collection("courses").doc("c1").set({
      name: "Bilim Kurs",
      managerId: MANAGER_UID,
      joinCode: "TCH123",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    managerDb.collection("teacherJoinCodes").doc("TCH123").set({
      courseId: "c1",
      courseName: "Bilim Kurs",
      managerId: MANAGER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(teacherDb.collection("teacherJoinCodes").doc("TCH123").get());
  await assertFails(teacherDb.collection("teacherJoinCodes").get());

  // Teacher registers themselves with real course managerId
  await assertSucceeds(
    teacherDb.collection("courses").doc("c1").collection("teachers").doc(TEACHER_UID).set({
      teacherId: TEACHER_UID,
      displayName: "Selin Hoca",
      branch: "Matematik",
      courseId: "c1",
      managerId: MANAGER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Wrong managerId rejected
  await assertFails(
    strangerDb.collection("courses").doc("c1").collection("teachers").doc(STRANGER_UID).set({
      teacherId: STRANGER_UID,
      displayName: "Fake",
      branch: "Fizik",
      courseId: "c1",
      managerId: STRANGER_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Manager and teacher itself can read roster; stranger denied
  await assertSucceeds(managerDb.collection("courses").doc("c1").collection("teachers").doc(TEACHER_UID).get());
  await assertSucceeds(teacherDb.collection("courses").doc("c1").collection("teachers").doc(TEACHER_UID).get());
  await assertFails(strangerDb.collection("courses").doc("c1").collection("teachers").doc(TEACHER_UID).get());
});

test("Same-course students can read course rankings while other courses are denied", async () => {
  const now = new Date(Date.now() - 1000);
  const studentADb = testEnv.authenticatedContext("student_a").firestore();
  const studentBDb = testEnv.authenticatedContext("student_b").firestore();
  const strangerDb = testEnv.authenticatedContext(STRANGER_UID).firestore();

  const baseProfile = (uid, courseId) => ({
    userId: uid,
    displayName: uid,
    email: `${uid}@example.com`,
    role: "STUDENT",
    gradeLevel: 12,
    gradeStage: "HIGH_SCHOOL",
    linkCode: "LINK12",
    courseId,
    classId: "cls1",
    courseName: "Kurs A",
    className: "12-A",
    branch: "",
    parentIds: [],
    linkedStudentIds: [],
    createdAt: now,
    updatedAt: now,
  });

  await assertSucceeds(studentADb.collection("users").doc("student_a").set(baseProfile("student_a", "course_alpha")));
  await assertSucceeds(studentBDb.collection("users").doc("student_b").set(baseProfile("student_b", "course_alpha")));
  await assertSucceeds(strangerDb.collection("users").doc(STRANGER_UID).set(baseProfile(STRANGER_UID, "course_beta")));

  await assertSucceeds(
    studentADb.collection("studentSummaries").doc("student_a").set({
      studentId: "student_a",
      displayName: "Ali",
      gradeLevel: 12,
      gradeStage: "HIGH_SCHOOL",
      averageNet: 88.5,
      lastExamNet: 91.0,
      lastExamName: "TYT-1",
      classRank: 1,
      courseRank: 1,
      generalEvaluation: "",
      courseId: "course_alpha",
      classId: "cls1",
      className: "12-A",
      managerId: MANAGER_UID,
      parentIds: [],
      teacherIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Same-course student B can read ranking list
  await assertSucceeds(studentBDb.collection("studentSummaries").where("courseId", "==", "course_alpha").get());
  // Cross-course stranger is denied
  await assertFails(strangerDb.collection("studentSummaries").where("courseId", "==", "course_alpha").get());
  await assertFails(strangerDb.collection("studentSummaries").doc("student_a").get());
});

test("ExamSummary accepts class and course rank fields", async () => {
  const now = new Date(Date.now() - 1000);
  const studentDb = testEnv.authenticatedContext(STUDENT_UID).firestore();

  await assertSucceeds(
    studentDb.collection("examSummaries").doc("ranked_exam").set({
      studentId: STUDENT_UID,
      studentName: "Elif Yilmaz",
      publisher: "3D",
      bookletName: "TG-2",
      examDate: "20.11.2026",
      examType: "TYT",
      totalNet: 92.25,
      totalCorrect: 96,
      totalWrong: 15,
      totalBlank: 9,
      subjectResults: [],
      courseId: "course_alpha",
      classId: "cls1",
      managerId: MANAGER_UID,
      classRank: 2,
      courseRank: 5,
      classTotal: 24,
      courseTotal: 110,
      parentIds: [],
      teacherIds: [],
      createdAt: now,
      updatedAt: now,
    })
  );
});
