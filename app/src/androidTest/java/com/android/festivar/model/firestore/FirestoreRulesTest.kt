// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.firestore

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.android.festivar.FirebaseEmulatorSetup
import com.android.festivar.model.audio.AudioRepository
import com.android.festivar.model.authentication.AuthRepository
import com.android.festivar.model.chat.Chat
import com.android.festivar.model.chat.ChatMessage
import com.android.festivar.model.chat.ChatRepositoryFirebase
import com.android.festivar.model.chat.MessageContent
import com.android.festivar.model.datarepository.DataRepository
import com.android.festivar.model.datarepository.DataRepositoryFirebase
import com.android.festivar.model.event.Event
import com.android.festivar.model.event.EventRepositoryFirebase
import com.android.festivar.model.event.announcement.Announcement
import com.android.festivar.model.event.joinCodeOf
import com.android.festivar.model.event.role.Role
import com.android.festivar.model.map.area.SiteArea
import com.android.festivar.model.map.area.SiteAreasRepositoryFirebase
import com.android.festivar.model.map.geometry.LocalPosition
import com.android.festivar.model.map.placedobject.PlacedObject
import com.android.festivar.model.map.placedobject.PlacedObjectKind
import com.android.festivar.model.map.placedobject.PlacedObjectsRepositoryFirebase
import com.android.festivar.model.offline.PendingChangesStore
import com.android.festivar.model.task.Task
import com.android.festivar.model.task.TaskRepositoryFirebase
import com.android.festivar.model.user.User
import com.android.festivar.model.user.UsersRepositoryFirebase
import com.android.festivar.model.voicenote.VoiceNote
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.firestore
import io.mockk.mockk
import java.time.Duration
import java.time.ZonedDateTime
import java.util.UUID
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The argument of the test runner that says the emulator runs `firestore.rules`. */
private const val RULES_ARGUMENT = "firestoreRules"
private const val PASSWORD = "password-1"

/**
 * Runs the operations of the app against `firestore.rules`, the rules deployed, each one signed in
 * as a member with the role that does it.
 *
 * The other instrumented tests run with `firestore.test.rules`, which accepts every signed-in
 * write, so this test is skipped with them. It runs alone, on an emulator started with
 * `firebase.json` and with the argument [RULES_ARGUMENT] (see the README).
 *
 * Every test starts from a new event, built by the same operations:
 * - it has one member for each [Role];
 * - its tasks are [taskB] then [taskA], which is not the order of their ids, as Firestore gives
 *   them; the staff member is assigned to [taskB];
 * - it has a private chat with the staff member and the team lead.
 */
@RunWith(AndroidJUnit4::class)
class FirestoreRulesTest {
  private val runId = UUID.randomUUID().toString()
  private val eventId = "event-$runId"
  private val taskA = "a-$runId"
  private val taskB = "b-$runId"
  private val privateChat = "chat-$runId"
  private val now = ZonedDateTime.parse("2026-07-01T14:00:00+02:00")

  /** The uid of the account of each role, and of a [STRANGER] who is not in the event. */
  private val uids = mutableMapOf<String, String>()

  // Pinned online with a store of their own, so that every operation is written at once.
  private val pendingChanges = PendingChangesStore()
  private val db by lazy { Firebase.firestore }
  private val users by lazy { UsersRepositoryFirebase(db, { pendingChanges }, { true }) }
  private val tasks by lazy { TaskRepositoryFirebase(db, { pendingChanges }, { true }) }
  private val events by lazy { EventRepositoryFirebase(db, { pendingChanges }, { true }) }
  private val chats by lazy { ChatRepositoryFirebase(db, { pendingChanges }, { true }) }
  private val objects by lazy { PlacedObjectsRepositoryFirebase(db) }
  private val areas by lazy { SiteAreasRepositoryFirebase(db) }
  private val data: DataRepository by lazy {
    DataRepositoryFirebase(
        mockk<AuthRepository>(),
        tasks,
        events,
        users,
        chats,
        placedObjectsRepository = objects,
        siteAreasRepository = areas,
        audioRepository = mockk<AudioRepository>(relaxed = true),
        pendingChangesStore = { pendingChanges },
        online = { true },
    )
  }

  @Before
  fun setUp() = runBlocking {
    assumeTrue(
        "Only runs on an emulator with firestore.rules",
        InstrumentationRegistry.getArguments().getString(RULES_ARGUMENT) == "true",
    )
    FirebaseEmulatorSetup.configure()
    (Role.entries.map { it.name } + STRANGER).forEach { createAccount(it) }

    signedInAs(Role.OWNER) {
      data.createEvent(
          Event(
              eventId = eventId,
              ownerId = uid(Role.OWNER),
              title = "Summer festival",
              members = listOf(users.getUser(uid(Role.OWNER))),
              startDate = now,
              endDate = now.plusHours(9),
          )
      )
    }
    Role.entries
        .filter { it != Role.OWNER }
        .forEach { signedInAs(it) { data.joinEvent(eventId, uid(it)) } }
    giveRole(Role.OWNER, Role.ADMIN)
    giveRole(Role.ADMIN, Role.STAFF_MANAGER)
    giveRole(Role.STAFF_MANAGER, Role.TEAM_LEAD)
    giveRole(Role.STAFF_MANAGER, Role.STAFF)
    signedInAs(Role.TEAM_LEAD) {
      data.addTask(newTask(taskB))
      data.addTask(newTask(taskA))
    }
    signedInAs(Role.STAFF_MANAGER) {
      val members = listOf(uid(Role.STAFF), uid(Role.TEAM_LEAD))
      data.createChat(Chat(privateChat, eventId, "Private", members = members))
    }
    signedInAs(Role.STAFF) { data.joinTask(taskB, uid(Role.STAFF)) }
  }

  // The documents stay: the emulator only lives for this test, and the rules would refuse to let
  // one account delete them all.
  @After fun tearDown() = Firebase.auth.signOut()

  // ********************************* Helpers ********************************* //

  private fun uid(role: Role) = uids.getValue(role.name)

  private fun email(who: String) = "${who.lowercase()}-$runId@example.com"

  /** Creates the account of [who] and its profile, as a sign-up does. */
  private suspend fun createAccount(who: String) {
    val account = Firebase.auth.createUserWithEmailAndPassword(email(who), PASSWORD).await().user
    uids[who] = checkNotNull(account).uid
    users.addUser(User(account.uid, name = who, email = email(who)))
  }

  private suspend fun <T> signedInAs(who: String, block: suspend () -> T): T {
    Firebase.auth.signInWithEmailAndPassword(email(who), PASSWORD).await()
    return block()
  }

  private suspend fun <T> signedInAs(role: Role, block: suspend () -> T): T =
      signedInAs(role.name, block)

  /** Makes [actor] give [role] to the account named after it. */
  private suspend fun giveRole(actor: Role, role: Role) =
      signedInAs(actor) { data.changeRole(eventId, uid(actor), uid(role), role) }

  private fun newTask(taskId: String, assignees: List<User> = emptyList()) =
      Task(
          taskId = taskId,
          eventId = eventId,
          title = "Set up the stage",
          maxAssign = 3,
          assignees = assignees,
          ownerId = uid(Role.TEAM_LEAD),
      )

  private fun message(id: String, author: Role) =
      ChatMessage(id, uid(author), now, MessageContent.Text("Hello"))

  /** Checks that the rules, and not the app, refuse [write] to [who]. */
  private suspend fun assertRefused(who: String, write: suspend () -> Unit) {
    val error = signedInAs(who) { runCatching { write() }.exceptionOrNull() }
    val code =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
            ?.code
    assertEquals(
        "$who was not refused: $error",
        FirebaseFirestoreException.Code.PERMISSION_DENIED,
        code,
    )
  }

  /** Checks that nothing of the event holds [role] anymore, nor their user the event. */
  private suspend fun assertLeft(role: Role) =
      signedInAs(Role.OWNER) {
        val event = events.getEvent(eventId)
        assertFalse(uid(role) in event.members.map { it.uid })
        assertFalse(uid(role) in event.roles)
        assertEquals(listOf(taskB, taskA), event.tasks.map { it.taskId })
        assertTrue(event.tasks.none { task -> task.assignees.any { it.uid == uid(role) } })
        assertFalse(uid(role) in chats.getChat(privateChat).members)
        val user = users.getUser(uid(role))
        assertEquals(emptyList<String>(), user.joinedEvents)
        assertEquals(emptyList<String>(), user.tasksAssigned)
      }

  // ********************************* Members ********************************* //

  /** Breaks if the rules refuse a kick, e.g. because it changes the order of the tasks. */
  @Test
  fun kickMember_byAnAdmin_removesTheMemberEverywhere() = runBlocking {
    signedInAs(Role.ADMIN) { data.kickMember(eventId, uid(Role.ADMIN), uid(Role.STAFF)) }

    assertLeft(Role.STAFF)
  }

  /** Breaks if the rules let a role that cannot kick, or one not above the member, remove them. */
  @Test
  fun kickMember_withoutTheRoleForIt_isRefused() = runBlocking {
    val event = signedInAs(Role.OWNER) { events.getEvent(eventId) }

    // Written directly, as the app checks the role before.
    assertRefused(Role.STAFF_MANAGER.name) {
      events.editEvent(eventId, event.removeMember(uid(Role.STAFF)))
    }
    signedInAs(Role.OWNER) {
      data.changeRole(eventId, uid(Role.OWNER), uid(Role.STAFF_MANAGER), Role.ADMIN)
    }
    val eventWithTwoAdmins = signedInAs(Role.OWNER) { events.getEvent(eventId) }
    assertRefused(Role.ADMIN.name) {
      events.editEvent(eventId, eventWithTwoAdmins.removeMember(uid(Role.STAFF_MANAGER)))
    }
  }

  /**
   * Breaks if the rules refuse a quit, e.g. because a member who just left the event cannot remove
   * themselves from its private chat, or if they can still read this chat afterwards.
   */
  @Test
  fun quitEvent_inAPrivateChat_removesTheMemberEverywhere() = runBlocking {
    signedInAs(Role.STAFF) { data.quitEvent(eventId, uid(Role.STAFF)) }

    assertLeft(Role.STAFF)
    assertRefused(Role.STAFF.name) { chats.getChat(privateChat) }
  }

  /** Breaks if the rules refuse a change to visitor, which also unassigns the member. */
  @Test
  fun changeRole_toVisitor_unassignsTheMember() = runBlocking {
    signedInAs(Role.STAFF_MANAGER) {
      data.changeRole(eventId, uid(Role.STAFF_MANAGER), uid(Role.STAFF), Role.VISITOR)
    }

    signedInAs(Role.OWNER) {
      val event = events.getEvent(eventId)
      assertEquals(Role.VISITOR, event.roleOf(uid(Role.STAFF)))
      assertEquals(listOf(taskB, taskA), event.tasks.map { it.taskId })
      assertTrue(event.tasks.all { it.assignees.isEmpty() })
      assertEquals(emptyList<String>(), users.getUser(uid(Role.STAFF)).tasksAssigned)
    }
  }

  /** Breaks if the rules let a member give themselves a role. */
  @Test
  fun changeRole_ofOneself_isRefused() = runBlocking {
    val event = signedInAs(Role.OWNER) { events.getEvent(eventId) }

    listOf(Role.VISITOR, Role.STAFF_MANAGER).forEach { role ->
      assertRefused(role.name) {
        events.editEvent(eventId, event.copy(roles = event.roles + (uid(role) to Role.ADMIN)))
      }
    }
  }

  // ********************************* Event ********************************* //

  /** Breaks if the rules refuse a change of the event or of its announcements to the right role. */
  @Test
  fun eventAndAnnouncements_areEditedByTheRolesForIt() = runBlocking {
    val announcement = Announcement("announcement", "Welcome", uid(Role.TEAM_LEAD), updatedAt = now)

    signedInAs(Role.STAFF_MANAGER) {
      events.editEvent(eventId, events.getEvent(eventId).copy(title = "Winter festival"))
    }
    signedInAs(Role.TEAM_LEAD) {
      events.addAnnouncement(eventId, announcement)
      events.editAnnouncement(eventId, announcement.copy(title = "Welcome all"))
      events.setAnnouncementPinned(eventId, "announcement", true)
    }

    val event = signedInAs(Role.OWNER) { events.getEvent(eventId) }
    assertEquals("Winter festival", event.title)
    assertEquals("Welcome all", event.announcements.single().title)
    assertTrue(event.announcements.single().pinned)
    signedInAs(Role.TEAM_LEAD) { events.deleteAnnouncement(eventId, "announcement") }
  }

  /** Breaks if someone who is not a member cannot find the event by its code, needed to join it. */
  @Test
  fun getEventsByJoinCode_asAStranger_findsTheEvent() = runBlocking {
    val code = joinCodeOf(signedInAs(Role.OWNER) { events.getEvent(eventId) })

    val found = signedInAs(STRANGER) { events.getEventsByJoinCode(code) }

    assertTrue(found.any { it.eventId == eventId })
  }

  /**
   * Breaks if the rules refuse a step of the deletion of an event with tasks, chats and a site, or
   * let another role than the owner delete it.
   */
  @Test
  fun deleteEvent_byTheOwnerOnly_deletesEverything() = runBlocking {
    signedInAs(Role.STAFF_MANAGER) {
      data.addArea(SiteArea("area", eventId, "Entrance"))
      objects.addObject(stage())
    }
    assertRefused(Role.ADMIN.name) { events.deleteEvent(eventId) }

    signedInAs(Role.OWNER) { data.deleteEvent(eventId) }

    signedInAs(Role.STAFF) {
      assertTrue(
          runCatching { events.getEvent(eventId) }.exceptionOrNull() is NoSuchElementException
      )
      assertEquals(emptyList<Task>(), tasks.getAllTasks(eventId))
      val user = users.getUser(uid(Role.STAFF))
      assertEquals(emptyList<String>(), user.joinedEvents)
      assertEquals(emptyList<String>(), user.tasksAssigned)
    }
  }

  // ********************************* Tasks ********************************* //

  /** Breaks if the rules refuse a staff member to take, give back or complete a task. */
  @Test
  fun tasks_areTakenAndCompletedByTheStaff() = runBlocking {
    signedInAs(Role.STAFF) {
      data.joinTask(taskA, uid(Role.STAFF))
      data.quitTask(taskA, uid(Role.STAFF))
      data.markTaskDone(taskB, uid(Role.STAFF))

      assertEquals(emptyList<User>(), tasks.getTask(taskA).assignees)
      assertTrue(tasks.getTask(taskB).completed)
      assertEquals(listOf(taskB), users.getUser(uid(Role.STAFF)).tasksAssigned)
    }
  }

  /** Breaks if the rules refuse a team lead to create, edit or delete a task with assignees. */
  @Test
  fun tasks_areManagedByTheTeamLead() = runBlocking {
    val taskC = "c-$runId"
    val note = VoiceNote("note", "https://example.com/note", Duration.ofSeconds(3), now, listOf(1f))

    signedInAs(Role.TEAM_LEAD) {
      data.addTask(newTask(taskC, assignees = listOf(users.getUser(uid(Role.STAFF)))))
      tasks.editTask(taskC, tasks.getTask(taskC).copy(title = "Clean up").attachVoiceNote(note))
      assertEquals("Clean up", tasks.getTask(taskC).title)
      data.deleteTask(taskC)

      assertEquals(listOf(taskB, taskA), events.getEvent(eventId).tasks.map { it.taskId })
      assertEquals(listOf(taskB), users.getUser(uid(Role.STAFF)).tasksAssigned)
    }
  }

  // ********************************* Chats and site ********************************* //

  /** Breaks if the rules refuse a member to write in their chats, or a manager to manage them. */
  @Test
  fun chats_areUsedByTheirMembersAndManagedByTheStaffManager() = runBlocking {
    signedInAs(Role.STAFF) {
      chats.addMessage(eventId, message("m1", Role.STAFF))
      chats.addMessage(privateChat, message("m2", Role.STAFF))
      data.deleteMessage(privateChat, "m2")
      assertEquals(listOf("m1"), chats.getChat(eventId).messages.map { it.messageId })
    }
    signedInAs(Role.STAFF_MANAGER) {
      chats.editChat(privateChat, chats.getChat(privateChat).copy(name = "Stage"))
      assertEquals("Stage", chats.getChat(privateChat).name)
      data.deleteChat(privateChat)
      assertEquals(listOf(eventId), events.getEvent(eventId).chatIds)
    }
  }

  /** Breaks if the rules refuse a manager to edit the site, or a staff member to see it. */
  @Test
  fun site_isEditedByTheStaffManagerAndSeenByTheStaff() = runBlocking {
    signedInAs(Role.STAFF_MANAGER) {
      data.addArea(SiteArea("area", eventId, "Entrance"))
      data.renameArea(eventId, "area", "Main entrance")
      objects.addObject(stage())
    }
    signedInAs(Role.STAFF) {
      assertEquals(listOf("Main entrance"), areas.getAreas(eventId).map { it.name })
      assertEquals(listOf("stage"), objects.getObjects(eventId).map { it.objectId })
    }
    signedInAs(Role.STAFF_MANAGER) {
      data.deleteArea(eventId, "area")
      assertEquals(emptyList<PlacedObject>(), objects.getObjects(eventId))
    }
  }

  /** Breaks if the rules let a visitor write in the event, or a stranger read its chats. */
  @Test
  fun visitorsAndStrangers_areRefused() = runBlocking {
    val event = signedInAs(Role.OWNER) { events.getEvent(eventId) }
    val visitor = Role.VISITOR.name

    assertRefused(visitor) { events.editEvent(eventId, event.copy(title = "Hacked")) }
    assertRefused(visitor) { tasks.addTask(newTask("d-$runId")) }
    assertRefused(visitor) { tasks.deleteTask(taskA) }
    assertRefused(visitor) { chats.addMessage(eventId, message("m1", Role.VISITOR)) }
    assertRefused(visitor) { areas.addArea(SiteArea("area", eventId, "Entrance")) }
    assertRefused(visitor) { areas.getAreas(eventId) }
    assertRefused(STRANGER) { chats.getChat(eventId) }
    assertRefused(STRANGER) { events.editEvent(eventId, event.copy(title = "Hacked")) }
  }

  /** An object in the area "area" of the event. */
  private fun stage() =
      PlacedObject(
          objectId = "stage",
          eventId = eventId,
          name = "Main stage",
          kind = PlacedObjectKind.STAGE,
          position = LocalPosition(12.0, -4.0),
          widthMeters = 8.0,
          depthMeters = 6.0,
          heightMeters = 3.0,
          rotationDegrees = 90.0,
          areaId = "area",
      )

  private companion object {
    const val STRANGER = "stranger"
  }
}
