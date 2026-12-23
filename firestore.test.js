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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

// --- 1. USER PROFILE & PRIVATE SUBCOLLECTIONS ---

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("events").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("groups").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get());
});

test("User profile: owner create/update succeeds; cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Kim",
      city: "New York",
      passions: ["Painting", "Hiking"],
      onboardingDone: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update of passions & city succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      passions: ["Painting", "Hiking", "Ceramics"],
      updatedAt: pastDate(1000),
    })
  );

  // Ghost field injection fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(200),
      updatedAt: pastDate(200),
    })
  );

  // Cross-user read & write fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ city: "Hijacked", updatedAt: pastDate(500) }));

  // User-scoped subcollections (rsvps, bookmarks, joinedGroups)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rsvps").doc("evt_1").set({
      eventId: "evt_1",
      title: "Hang out at the park",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("rsvps").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("rsvps").get());
});

// --- 2. EVENTS & ATTENDEES ---

test("Events: filtered public query succeeds; unfiltered query & unauthorized edits fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("events").doc("evt_park").set({
      hostUid: ALICE_UID,
      hostName: "Alice Kim",
      title: "Hang out at the park",
      description: "Picnic and games in Central Park.",
      category: "Social activities",
      timeBucket: "today",
      dateTimeLabel: "Tue, Jun 10 • 11:30 AM",
      scheduledAtMillis: Date.now() + 3600000,
      venueName: "Central Park",
      mapX: 0.45,
      mapY: 0.35,
      groupId: "grp_food",
      groupName: "NYC Food Fanatics",
      rating: 4.9,
      attendeeCount: 107,
      coverKey: "picnic",
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Negative scheduledAtMillis rejected
  await assertFails(
    aliceDb.collection("events").doc("evt_bad_time").set({
      hostUid: ALICE_UID,
      hostName: "Alice Kim",
      title: "Invalid Time",
      description: "",
      category: "Social activities",
      timeBucket: "today",
      dateTimeLabel: "Past",
      scheduledAtMillis: -5,
      venueName: "Central Park",
      mapX: 0.45,
      mapY: 0.35,
      groupId: "grp_food",
      groupName: "NYC Food Fanatics",
      rating: 4.9,
      attendeeCount: 1,
      coverKey: "picnic",
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Query aligned with rule passes
  await assertSucceeds(aliceDb.collection("events").where("visibility", "==", "public").get());
  await assertSucceeds(bobDb.collection("events").where("visibility", "==", "public").get());

  // Unfiltered query fails
  await assertFails(bobDb.collection("events").get());

  // @DocumentId 'id' inside body rejected
  await assertFails(
    aliceDb.collection("events").doc("evt_bad").set({
      id: "evt_bad",
      hostUid: ALICE_UID,
      hostName: "Alice",
      title: "Bad Event",
      description: "",
      category: "Hobbies",
      timeBucket: "upcoming",
      dateTimeLabel: "Fri 6 PM",
      venueName: "SoHo",
      mapX: 0.5,
      mapY: 0.5,
      groupId: "grp_1",
      groupName: "Club",
      rating: 4.8,
      attendeeCount: 1,
      coverKey: "picnic",
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can increment attendeeCount by +1 and write own attendee doc
  await assertSucceeds(
    bobDb.collection("events").doc("evt_park").update({
      attendeeCount: 108,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("events").doc("evt_park").collection("attendees").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Lee",
      avatarInitials: "BL",
      visibility: "public",
      createdAt: pastDate(1000),
    })
  );

  // Bob CANNOT hijack event title or jump attendeeCount by +50
  await assertFails(
    bobDb.collection("events").doc("evt_park").update({
      title: "Hacked",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("events").doc("evt_park").update({
      attendeeCount: 158,
      updatedAt: pastDate(500),
    })
  );
});

// --- 3. GROUPS ---

test("Groups: public filtered list & join increment succeed; non-owner title edit fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_botanical").set({
      ownerUid: ALICE_UID,
      name: "Faye - Botanical Studio",
      description: "Plant lovers and weekend ceramic workshops.",
      category: "Hobbies",
      city: "New York",
      memberCount: 35,
      coverKey: "pottery",
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("groups").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("groups").get());

  await assertSucceeds(
    bobDb.collection("groups").doc("grp_botanical").update({
      memberCount: 36,
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(
    bobDb.collection("groups").doc("grp_botanical").update({
      name: "Stolen Group",
      updatedAt: pastDate(500),
    })
  );
});

test("Groups organizer lifecycle: edit, reschedule, pass, step down, claim, delete & members", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_life").set({
      ownerUid: ALICE_UID,
      ownerName: "Alice Kim",
      name: "City Sketchers",
      description: "Sketching mornings.",
      category: "Arts & Culture",
      city: "New York",
      memberCount: 2,
      coverKey: "welcome",
      nextSessionLabel: "Sat, Jun 28 • 10:00 AM",
      nextSessionAtMillis: Date.now() + 86400000,
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Members subcollection join & list
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_life").collection("members").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Lee",
      avatarInitials: "BL",
      visibility: "public",
      createdAt: pastDate(5000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_life").collection("members").where("visibility", "==", "public").get()
  );

  // Organizer edits & reschedules group
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_life").update({
      name: "NYC Urban Sketchers",
      nextSessionLabel: "Sun, Jun 29 • 2:00 PM",
      nextSessionAtMillis: Date.now() + 172800000,
      updatedAt: pastDate(4000),
    })
  );

  // Non-organizer cannot hijack or reschedule while Alice is organizer
  await assertFails(
    bobDb.collection("groups").doc("grp_life").update({
      ownerUid: BOB_UID,
      ownerName: "Bob Lee",
      updatedAt: pastDate(3500),
    })
  );
  await assertFails(
    bobDb.collection("groups").doc("grp_life").update({
      nextSessionLabel: "Hacked time",
      updatedAt: pastDate(3500),
    })
  );

  // Organizer passes ownership to Bob
  await assertSucceeds(
    aliceDb.collection("groups").doc("grp_life").update({
      ownerUid: BOB_UID,
      ownerName: "Bob Lee",
      updatedAt: pastDate(3000),
    })
  );

  // Now Bob can step down leaving ownerUid empty (and decrement memberCount)
  await assertSucceeds(
    bobDb.collection("groups").doc("grp_life").update({
      ownerUid: "",
      ownerName: "",
      memberCount: 1,
      updatedAt: pastDate(2000),
    })
  );

  // Charlie cannot edit name while ownerless, nor delete ownerless group
  await assertFails(
    charlieDb.collection("groups").doc("grp_life").update({
      name: "Unclaimed Hijack",
      updatedAt: pastDate(1500),
    })
  );
  await assertFails(charlieDb.collection("groups").doc("grp_life").delete());

  // Charlie claims ownerless group as new organizer and joins (+1)
  await assertSucceeds(
    charlieDb.collection("groups").doc("grp_life").update({
      ownerUid: "charlie_789",
      ownerName: "Charlie Park",
      memberCount: 2,
      updatedAt: pastDate(1000),
    })
  );

  // Alice cannot delete now; Charlie (current organizer) can delete
  await assertFails(aliceDb.collection("groups").doc("grp_life").delete());
  await assertSucceeds(charlieDb.collection("groups").doc("grp_life").delete());
});

// --- 4. CONVERSATIONS & MESSAGES ---

test("Conversations & Messages: participant access succeeds; non-participant denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      title: "Picnic Crew",
      groupChat: true,
      creatorUid: ALICE_UID,
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: ["Alice Kim", "Bob Lee"],
      lastMessage: "See you at noon!",
      lastSenderUid: ALICE_UID,
      unreadByUids: [BOB_UID],
      avatarKey: "picnic",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Participant filtered list succeeds
  await assertSucceeds(
    bobDb.collection("conversations").where("participantUids", "array-contains", BOB_UID).get()
  );
  // Non-participant cannot read or query
  await assertFails(charlieDb.collection("conversations").doc("conv_1").get());
  await assertFails(
    charlieDb.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get()
  );

  // Bob sends a message with denormalized participantUids
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      conversationId: "conv_1",
      senderUid: BOB_UID,
      senderName: "Bob Lee",
      text: "Bringing lemonade!",
      participantUids: [ALICE_UID, BOB_UID],
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .where("participantUids", "array-contains", ALICE_UID)
      .get()
  );

  // Charlie cannot read Alice's message, run unfiltered query, or query Alice's participantUids
  await assertFails(
    charlieDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc("conv_1").collection("messages").get()
  );
  await assertFails(
    charlieDb
      .collection("conversations")
      .doc("conv_1")
      .collection("messages")
      .where("participantUids", "array-contains", ALICE_UID)
      .get()
  );
  await assertFails(
    charlieDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_bad").set({
      conversationId: "conv_1",
      senderUid: "charlie_789",
      senderName: "Charlie",
      text: "Intruder",
      participantUids: ["charlie_789"],
      createdAt: pastDate(500),
    })
  );
});

test("Event group chat: only attendees can create, read, and join event chat", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("events").doc("evt_chat").set({
      hostUid: ALICE_UID,
      hostName: "Alice Kim",
      title: "Rooftop Coffee",
      description: "Meetup on the roof",
      category: "Social activities",
      timeBucket: "today",
      dateTimeLabel: "Today • 3:00 PM",
      venueName: "Bryant Park",
      mapX: 0.5,
      mapY: 0.5,
      groupId: "grp_1",
      groupName: "Coffee Club",
      rating: 4.9,
      attendeeCount: 1,
      coverKey: "picnic",
      visibility: "public",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice and Bob RSVP as attendees; Charlie does not
  await assertSucceeds(
    aliceDb.collection("events").doc("evt_chat").collection("attendees").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Kim",
      avatarInitials: "AK",
      visibility: "public",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("events").doc("evt_chat").collection("attendees").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob Lee",
      avatarInitials: "BL",
      visibility: "public",
      createdAt: now,
    })
  );

  // Non-attendee Charlie cannot create event group chat
  await assertFails(
    charlieDb.collection("conversations").doc("conv_evt_evt_chat").set({
      title: "Rooftop Coffee",
      groupChat: true,
      eventId: "evt_chat",
      creatorUid: "charlie_789",
      participantUids: ["charlie_789"],
      participantNames: ["Charlie"],
      lastMessage: "Hi",
      lastSenderUid: "charlie_789",
      unreadByUids: [],
      avatarKey: "picnic",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Attendee Alice creates event group chat
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_evt_evt_chat").set({
      title: "Rooftop Coffee",
      groupChat: true,
      eventId: "evt_chat",
      creatorUid: ALICE_UID,
      participantUids: [ALICE_UID],
      participantNames: ["Alice Kim"],
      lastMessage: "Welcome!",
      lastSenderUid: ALICE_UID,
      unreadByUids: [],
      avatarKey: "picnic",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Attendee Bob can read and join event group chat; non-attendee Charlie cannot
  await assertSucceeds(bobDb.collection("conversations").doc("conv_evt_evt_chat").get());
  await assertFails(charlieDb.collection("conversations").doc("conv_evt_evt_chat").get());

  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_evt_evt_chat").update({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: ["Alice Kim", "Bob Lee"],
      updatedAt: pastDate(500),
    })
  );

  await assertFails(
    charlieDb.collection("conversations").doc("conv_evt_evt_chat").update({
      participantUids: [ALICE_UID, BOB_UID, "charlie_789"],
      participantNames: ["Alice Kim", "Bob Lee", "Charlie"],
      updatedAt: pastDate(400),
    })
  );
});
