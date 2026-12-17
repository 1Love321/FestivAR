---
co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
tags: [festivar, chat]
area: Chat
---
<!-- Co-authored-by: Claude Fable 5.2 <noreply@anthropic.com> -->
<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->
# Chat

Every event has a general chat, created with the event, and any number of named team chats created by members whose role allows it. Event members who may see chats open the list from the event details or from the My chats tab of the bottom bar, read a conversation, and send text messages, images and voice messages. Chats are stored as one Firestore document each in the `chats` collection, and the conversation is refreshed by polling, not by a listener.

## Notes

- [[My chats]]: the events of the user that have a chat they can see, each with the last message, opened from the My chats tab.
- [[Chats overview]]: the list of an event's chats ("Everyone" and "Your chats"), with the last message of each and the "New chat" button.
- [[Create chat]]: the form to name a chat and choose its members among the event's members.
- [[Chat details]]: the name and members of one chat, with the menu to edit or delete it.
- [[Edit chat]]: the form to rename a chat and change its members.
- [[Chat conversation]]: the message list of one chat, grouped by day, with the input bar to send text and voice messages, and the deletion of own messages.
- [[Chat image attachments]]: picking, uploading, sending and displaying an image in a conversation, also full screen.
- [[Chat model]]: `Chat`, `ChatMessage`, `MessageContent`, `ChatRepository` and its implementations, the messages and edits kept offline, and the `ImageStorage` used for images.

## Permissions

| Action | Who |
|---|---|
| See the "Chats" row and the overview | Event members with `Permission.CAN_SEE_CHAT`: `STAFF`, `TEAM_LEAD`, `STAFF_MANAGER`, `ADMIN`, `OWNER`. |
| See the general chat in the overview | Everyone who can see the overview. |
| See a team chat in the overview | Its members only. |
| Create a chat | Event members with `Permission.CAN_CREATE_CHAT`: `STAFF_MANAGER`, `ADMIN`, `OWNER`. |
| Open a chat | Event members with `Permission.CAN_SEE_CHAT`; for a team chat, its members only. |
| Send in a chat | Anyone who can open it, when the chat has no stored members (the general chat); otherwise its members. |
| Delete a message | Its author. |
| Edit or delete a team chat | Its members with `Permission.CAN_CREATE_CHAT`. The general chat can be neither edited nor deleted. |

## Routes

| Destination | Route | Opened from |
|---|---|---|
| My chats | `MyChats` | The My chats tab of the bottom bar. |
| Chats overview | `ChatsOverview/{eventId}` | The "Chats" row of the event details, or a row of My chats. |
| Create chat | `CreateChat/{eventId}` | "New chat" in the overview. |
| Chat conversation | `Chat/{eventId}/{chatId}` | A row of the overview. |
| Chat details | `ChatDetails/{eventId}/{chatId}` | The chat conversation. |
| Edit chat | `EditChat/{chatId}` | "Edit chat" in the chat details. |

All of them are declared in `chatGraph` (`app/src/main/java/com/android/festivar/navigation/chat/ChatNavGraph.kt`), called from `MainActivity`, and wrapped in `RequireSignedIn`.

## Not in the code

- There is no way to edit a message.
- There are no unread counts and no notifications.

## Related

- [[Events]]
- [[Voice notes and audio]]
- [[Profile and users]]
- [[Data repository]]
- [[Shared components]]
- [[Navigation and app shell]]
