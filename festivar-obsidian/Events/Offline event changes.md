---
co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
tags: [festivar, events]
area: Events
---
# Offline event changes

Creating an event, editing it, kicking a member and changing a role work without a connection. The change is kept on the phone in the `PendingChangesStore`, shown at once, and sent when the connection comes back. This note describes the part that knows events and members; the store and the sync are described in [[Offline changes]].

## Behaviour

| Change | Kept by | Pending change |
|---|---|---|
| Creating an event | `DataRepository.createEvent` | `ACTION` in `EVENT_CREATIONS_COLLECTION` (`"event-creations"`), document id = event id, data = all the stored fields of the event |
| Editing an event | `EventRepositoryFirebase.editEvent` | `EDIT` in `"events"`, document id = event id, data = the stored fields without `EVENT_ACTION_FIELDS`, base data = the event as the phone has it |
| Kicking a member, changing a role | `DataRepository.kickMember`, `DataRepository.changeRole` | `ACTION` in `MEMBER_ACTIONS_COLLECTION` (`"member-actions"`), with its own random document id so that two actions are never merged |

- Each change is first checked on the data the phone has, with the same rules as online.
- `EVENT_ACTION_FIELDS` are `members`, `roles`, `tasks`, `chatIds`, `chatId` and `announcements`. Only actions change them, so a kept edit neither sends nor compares them.
- Changes also wait while the app is online, to be sent in order: an edit waits behind an edit or the creation of the same event. A kick or a role change waits behind another member action, an edit or the creation of the event, or a change of a task it writes; a kick also waits behind an edit of a chat of the event.
- Joining, leaving and deleting an event need the connection. Joining and leaving are also refused while an edit or the creation of the event waits (`IllegalStateException`). Leaving is refused too while a change of one of the member's tasks, an edit of a chat of the event or one of their messages waits.

## What is shown meanwhile

- `EventRepositoryFirebase.getEvent` and `getEventsForUser` give the events created offline as if they were stored, until they are sent.
- The edit waiting for an event is applied to the stored fields, without the `EVENT_ACTION_FIELDS`.
- Offline only, `Event.withMemberActions(actions)` applies the waiting member actions in their order: a kicked member is no longer listed, a member given a role has it. An action on a user who is not a member, or on the owner, is skipped.
- Offline only, `Task.withWaitingActions(store, userOf)` applies to a task the waiting task and member actions, in their order. `Task.withMemberActions(actions)` takes off the task the members who were kicked or given a role that cannot hold tasks. `TaskRepositoryFirebase` calls `withWaitingActions`, see [[Tasks model]].

## Sending

Each replayer sends the changes of one collection on reconnect. The first two below work on a `DataRepository` that has no change waiting and is always online, built by `PendingChangesSyncProvider.replayersOf`.

- `EventCreationReplayer(data, readStoredEvent)`: does nothing if the server already has the event; otherwise rebuilds it from the kept fields with `EventRepositoryFirebase.readStoredEvent` and calls `data.createEvent`, which also creates its chats and adds it to the joined events of its members. It then reads the event and its members again, so that the cache of the phone has them.
- `MemberActionReplayer(data)`: reads the event from the server. A kick of a user who is no longer a member, or a role the member already has, counts as done. Otherwise it calls `data.kickMember` or `data.changeRole`, which check the permission again on the latest roles. It then reads the event and the member again.
- The edits are sent by an `EditReplayer` for `"events"`: an edit is refused when the event was deleted or changed by someone else since, `EVENT_ACTION_FIELDS` aside.
- A creation or an action that is no longer possible is refused and dropped. When the server cannot be reached, it is sent again later (`replayAction`).

## Model

- `MemberAction(type, eventId, actorId, userId, role: Role? = null)`: `type` is `MemberActionType.KICK` or `CHANGE_ROLE`. `role` is set for a `CHANGE_ROLE` only, otherwise `IllegalArgumentException`. `toPendingChange()` and `MemberAction.fromPendingChange(change)` turn it into a pending change and back.
- `PendingChangesStore.waitingMemberActions()`: the member actions waiting, in order. `PendingChangesStore.isMemberActionWaitingOn(eventId)`: whether one waits for the event.
- `Event.toCreation()` and `Event.toStoredData()` (internal, in `EventRepositoryFirebase.kt`): the pending creation of an event, and the fields it is stored with.

## Files

- `app/src/main/java/com/android/festivar/model/event/EventCreationReplayer.kt`
- `app/src/main/java/com/android/festivar/model/event/MemberAction.kt`
- `app/src/main/java/com/android/festivar/model/event/MemberActionReplayer.kt`
- `app/src/main/java/com/android/festivar/model/event/WaitingMemberActions.kt`
- `app/src/main/java/com/android/festivar/model/event/EventRepositoryFirebase.kt`
- `app/src/main/java/com/android/festivar/model/datarepository/DataRepository.kt`

## Related

- [[Events]]
- [[Offline changes]], [[Data repository]], [[Cross-repository operations]]
- [[Events model]], [[Event roles]]
- [[Create event]], [[Edit event]], [[Event details]], [[Events overview]]
- [[Offline task actions]]
