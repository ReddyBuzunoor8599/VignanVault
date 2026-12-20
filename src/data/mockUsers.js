/**
 * Centralized mock users and initial notifications for VignanVault.
 * Authentication is simulated purely on the frontend during Phase 1.
 */

export const DEMO_USERS = {
  student: {
    id: "stu-2301a0512",
    role: "student",
    name: "Nikhil Sharma",
    email: "nikhil.sharma@vignan.edu.in",
    rollNumber: "2301A0512",
    branchId: "cse",
    branchCode: "CSE",
    branchName: "Computer Science & Engineering",
    yearId: "y2",
    yearLabel: "2nd Year",
    semesterId: "2-1",
    semesterLabel: "2-1",
    section: "Section A",
    phone: "+91 98480 11234",
    joinedDate: "Aug 2023",
  },
  faculty: {
    id: "fac-anitha",
    role: "faculty",
    name: "Dr. Anitha Rao",
    email: "anitha.rao@vignan.edu.in",
    employeeId: "VV-FAC-042",
    designation: "Associate Professor",
    department: "Computer Science & Engineering",
    branchId: "cse",
    branchCode: "CSE",
    office: "Block A, Room 308",
    phone: "+91 98480 55678",
    joinedDate: "Jul 2018",
    // Strict subject scoping for faculty demo account
    assignedSubjectIds: ["subj-cn", "subj-os", "subj-cn-lab", "subj-cse-31-cd"],
    storageQuotaBytes: 5 * 1024 * 1024 * 1024, // 5 GB demo quota
  },
};

export const INITIAL_NOTIFICATIONS = {
  student: [
    {
      id: "notif-s1",
      title: "New CN Unit 3 Notes Uploaded",
      description: "Dr. Anitha Rao added TCP Congestion Control slides to Computer Networks.",
      time: "2 hours ago",
      unread: true,
      subjectId: "subj-cn",
    },
    {
      id: "notif-s2",
      title: "DBMS Lab Manual Updated",
      description: "Week 6–8 SQL Triggers & Cursors manual is now available.",
      time: "Yesterday",
      unread: true,
      subjectId: "subj-dbms-lab",
    },
    {
      id: "notif-s3",
      title: "Previous Question Papers Added",
      description: "Mid-1 and Semester question papers (2022–2025) uploaded for OS.",
      time: "3 days ago",
      unread: false,
      subjectId: "subj-os",
    },
  ],
  faculty: [
    {
      id: "notif-f1",
      title: "Semester 2-1 Repository Active",
      description: "320 CSE 2nd Year students currently have read access to your subjects.",
      time: "1 hour ago",
      unread: true,
      subjectId: "subj-cn",
    },
    {
      id: "notif-f2",
      title: "CN Lab Packet Tracer Archive",
      description: "Topologies_Week5.zip reached 142 student downloads this week.",
      time: "Yesterday",
      unread: false,
      subjectId: "subj-cn-lab",
    },
    {
      id: "notif-f3",
      title: "Storage Usage Notice",
      description: "You are using under 5% of your 5 GB department faculty allocation.",
      time: "4 days ago",
      unread: false,
      subjectId: "subj-os",
    },
  ],
};
