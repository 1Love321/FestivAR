---
co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
tags: [festivar, data-repository]
area: Data repository
---
# Security rules

The rules that Firebase applies on the server to each read and write of the app. `firestore.rules` covers the Firestore documents and `storage.rules` the files. Both are at the root of the repository, and `firebase.json` points to them. `firestore.indexes.json` declares no index. Most instrumented tests run with `firestore.test.rules` instead (through `firebase.test.json`), which accepts every signed-in user, because they store data for made-up users; `FirestoreRulesTest` checks `firestore.rules` on its own.

Every rule needs a signed-in user; a guest account counts as signed in. A path that no rule matches is refused.

## Roles

`firestore.rules` gives each role a rank: `VISITOR` 0, `STAFF` 1, `TEAM_LEAD` 2, `STAFF_MANAGER` 3, `ADMIN` 4, `OWNER` 5, and -1 for a user who is not a member. The rank is read from the `roles` of the event document. The ranks copy `Role.kt` and must change with it (see [[Event roles]]).

## Firestore

| Documents | Read | Create | Update | Delete |
|---|---|---|---|---|
| `events/{eventId}` | any user | the user is the `ownerId`, a member and the `OWNER` | see below | `OWNER` |
| `tasks/{taskId}` | any user | `TEAM_LEAD` or above | see below | `TEAM_LEAD` or above |
| `users/{userId}` | any user | the user themselves, with empty `joinedEvents` and `tasksAssigned` | see below | any user |
| `chats/{chatId}` | any member of the event; a user listed in `members` may still get the chat after leaving the event | `STAFF_MANAGER` or above | see below | `STAFF_MANAGER` or above |
| `mapContents/{eventId}/areas` and `/objects` | `STAFF` or above | `STAFF_MANAGER` or above | `STAFF_MANAGER` or above | `STAFF_MANAGER` or above |

The rules also check the type and the limits of the stored fields, for example no duplicated id in a list, at most 100 announcements, a chat name of at most 80 characters, and a name of at most 40 characters for an area or an object.

An edit of an event, a task or a user that is written at once sends all the stored fields, so an update is judged on the fields that change (`changedKeys`). A field missing from an old document that the app fills with its default value does not count as changed. Each update must match one group:

**Event**
- Details (`title`, `description`, `startDate`, `endDate`, `location`, `closed`, `imageUrl`): `STAFF_MANAGER` or above.
- `tasks`: `TEAM_LEAD` or above. At most one task is added at a time, and it must exist and belong to the event.
- `announcements`: `TEAM_LEAD` or above. The rules cannot tell which announcement changed, so they do not check its author.
- `chatIds`: `STAFF_MANAGER` or above.
- Join: a user who is not a member adds only themselves, as a `VISITOR`.
- Leave or kick: exactly one member is removed, never the owner. It is the user themselves, or a member with a lower role than the user, who must be `ADMIN` or above.
- Role change: `STAFF_MANAGER` or above changes the role of one member. The roles before and after are both below their own.

**Task** (the `eventId` never changes)
- Any change: `TEAM_LEAD` or above.
- Take: a `STAFF` or above adds themselves to a task that is neither done nor full.
- Give back: any assignee removes themselves, even after leaving the event.
- Mark done: an assignee who is `STAFF` or above.

**User**
- The user themselves: any valid change.
- Another user: only removes entries of `joinedEvents` and `tasksAssigned`, or, as a `TEAM_LEAD` or above in the event of the task, appends to `tasksAssigned` one task whose owner or assignee is the user of the document.

**Chat** (the `eventId` never changes)
- `name` and `members`: `STAFF_MANAGER` or above.
- `messages`: `STAFF` or above, in the general chat of the event, in a chat with no members, or in a chat that lists them. The rules do not check who wrote a message.
- Leave: a user removes themselves from `members`.

## Storage

| Path | Read | Write | Delete |
|---|---|---|---|
| `image/pfp/{fileName}` | any user | any user; an image of at most 10 MB | any user |
| `image/{subFolder}/{file}` | any user | any user; an image under 10 MB | any user |
| `audio/voice-note/{taskId}/{file}` | any user, if the task exists | `TEAM_LEAD` or above in the event of the task; audio under 20 MB | `TEAM_LEAD` or above in the event of the task |
| `audio/chat/{chatId}/{file}` | any user | any user; audio under 20 MB | any user |

The rules of `audio/voice-note` read the task and its event in Firestore, so a voice note must be deleted before its task. See [[Voice notes and audio model]].

## Files

- `firestore.rules`
- `storage.rules`
- `firestore.indexes.json`
- `firebase.json`
- `firestore.test.rules`
- `firebase.test.json`

## Related

- [[Event roles]]
- [[Cross-repository operations]]
- [[Placed objects and site areas]]
- [[Data repository]]
- [[Offline changes]]
