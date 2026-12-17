// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Gemini <noreply@google.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Fable 5.1 <noreply@anthropic.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation

import java.net.URLEncoder

/**
 * The screens of the app. The name of an entry is the start of the route of its screen; the
 * functions of the companion object build the routes that carry arguments.
 */
enum class AppScreens {
  Login,
  ForgotPassword,
  SignUp,
  TaskOverview,
  EventsOverview,
  Profile,
  JoinEvent,
  EventDetails,
  EditEvent,
  EventMap,
  EventLocation,
  CreateEvent,
  CreateTask,
  CreateAnnouncement,
  AnnouncementDetails,
  EditAnnouncement,
  AnnouncementFeed,
  TaskDetails,
  EditTask,
  TaskMap,
  TaskLocation,
  MyTasks,
  ChatsOverview,
  Chat,
  CreateChat,
  EditChat,
  ChatDetails,
  MyChats,
  Ar;

  companion object {
    /**
     * Builds the route of the details of an event.
     *
     * @param eventId The id of the event to show.
     * @return The route to navigate to.
     */
    fun eventDetails(eventId: String) = "${EventDetails.name}/$eventId"

    /**
     * Builds the route of the form that edits an event.
     *
     * @param eventId The id of the event to edit.
     * @return The route to navigate to.
     */
    fun editEvent(eventId: String) = "${EditEvent.name}/$eventId"

    /**
     * Builds the route of the full-screen map of an event.
     *
     * @param eventId The id of the event whose map is shown.
     * @return The route to navigate to.
     */
    fun eventMap(eventId: String) = "${EventMap.name}/$eventId"

    /**
     * Builds the route of the position screen of an event.
     *
     * @param eventId The id of the event to place on the map.
     * @return The route to navigate to.
     */
    fun eventLocation(eventId: String) = "${EventLocation.name}/$eventId"

    /**
     * Builds the route of the details of a task.
     *
     * @param taskId The id of the task to show.
     * @param from Where the details are opened from, the event by default. It decides the selected
     *   tab of the bottom bar.
     * @return The route to navigate to.
     */
    fun taskDetails(taskId: String, from: TaskOrigin = TaskOrigin.EVENT) =
        "${TaskDetails.name}/$taskId?from=${from.name}"

    /**
     * Builds the route of the task board of an event.
     *
     * @param eventId The id of the event whose tasks are shown.
     * @return The route to navigate to.
     */
    fun taskOverview(eventId: String) = "${TaskOverview.name}/$eventId"

    /**
     * Builds the route of the form that creates a task.
     *
     * @param eventId The id of the event the task is created in.
     * @return The route to navigate to.
     */
    fun createTask(eventId: String) = "${CreateTask.name}/$eventId"

    /**
     * Builds the route of the form that edits a task.
     *
     * @param taskId The id of the task to edit.
     * @return The route to navigate to.
     */
    fun editTask(taskId: String) = "${EditTask.name}/$taskId"

    /**
     * Builds the route of the full-screen map of a task.
     *
     * @param taskId The id of the task shown on the map.
     * @return The route to navigate to.
     */
    fun taskMap(taskId: String) = "${TaskMap.name}/$taskId"

    /**
     * Builds the route of the screen that sets the location of a task.
     *
     * @param taskId The id of the task to place on the map.
     * @return The route to navigate to.
     */
    fun taskLocation(taskId: String) = "${TaskLocation.name}/$taskId"

    /**
     * Builds the route of the form that creates an announcement.
     *
     * @param eventId The id of the event the announcement is created in.
     * @return The route to navigate to.
     */
    fun createAnnouncement(eventId: String) = "${CreateAnnouncement.name}/$eventId"

    /**
     * Builds the route of the details of an announcement.
     *
     * @param eventId The id of the event of the announcement.
     * @param announcementId The id of the announcement to show.
     * @return The route to navigate to.
     */
    fun announcementDetails(eventId: String, announcementId: String) =
        "${AnnouncementDetails.name}/$eventId/$announcementId"

    /**
     * Builds the route of the form that edits an announcement.
     *
     * @param eventId The id of the event of the announcement.
     * @param announcementId The id of the announcement to edit.
     * @return The route to navigate to.
     */
    fun editAnnouncement(eventId: String, announcementId: String) =
        "${EditAnnouncement.name}/$eventId/$announcementId"

    /**
     * Builds the route of the announcements of an event.
     *
     * @param eventId The id of the event whose announcements are listed.
     * @return The route to navigate to.
     */
    fun announcementFeed(eventId: String) = "${AnnouncementFeed.name}/$eventId"

    /**
     * Builds the route of the chats of an event.
     *
     * @param eventId The id of the event whose chats are listed.
     * @return The route to navigate to.
     */
    fun chatsOverview(eventId: String) = "${ChatsOverview.name}/$eventId"

    /**
     * Builds the route of a chat.
     *
     * @param eventId The id of the event of the chat.
     * @param chatId The id of the chat to open.
     * @return The route to navigate to.
     */
    fun chat(eventId: String, chatId: String) = "${Chat.name}/$eventId/$chatId"

    /**
     * Builds the route of the form that creates a chat.
     *
     * @param eventId The id of the event the chat is created in.
     * @return The route to navigate to.
     */
    fun createChat(eventId: String) = "${CreateChat.name}/$eventId"

    /**
     * Builds the route of the details of a chat.
     *
     * @param eventId The id of the event of the chat.
     * @param chatId The id of the chat to show.
     * @return The route to navigate to.
     */
    fun chatDetails(eventId: String, chatId: String) = "${ChatDetails.name}/$eventId/$chatId"

    /**
     * Builds the route of the form that edits a chat.
     *
     * @param chatId The id of the chat to edit.
     * @return The route to navigate to.
     */
    fun editChat(chatId: String) = "${EditChat.name}/$chatId"

    /**
     * Builds the route of the AR view of an event.
     *
     * @param eventId The id of the event to show in AR.
     * @param title The name of the event, shown at the top of the view. It is encoded, since a name
     *   can hold any character.
     * @return The route to navigate to.
     */
    fun ar(eventId: String, title: String) =
        "${Ar.name}/$eventId?title=${URLEncoder.encode(title, "UTF-8").replace("+", "%20")}"
  }
}

/** Where a task's details were opened from; it decides the selected tab of the bottom bar. */
enum class TaskOrigin {
  EVENT,
  MY_TASKS,
}
