// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.images

import java.util.UUID

/** Stores the image files of the app: the ones of the events, the chats and the profiles. */
interface ImageStorage {
  /**
   * Generates a new unique identifier for an image.
   *
   * @return The new identifier.
   */
  fun getNewUid(): String

  /**
   * Uploads an image into a folder of the storage.
   *
   * @param storedImage The image to upload.
   * @param subFolder The folder to upload it in, such as `pfp` for the profile pictures.
   * @return The URL of the uploaded image.
   * @throws java.io.IOException If the storage cannot be reached or refuses the file.
   */
  suspend fun upload(storedImage: StoredImage, subFolder: String): String

  /**
   * Deletes an image of the storage.
   *
   * Deleting a file that does not exist does not throw, and a blank [imageUrl] does nothing.
   *
   * @param imageUrl The URL of the image, as given by [upload].
   * @throws java.io.IOException If the storage cannot be reached or refuses the deletion.
   */
  suspend fun delete(imageUrl: String)
}

/**
 * An [ImageStorage] that stores nothing, for the local repositories of the tests and the previews:
 * an upload gives the URI of the file on the phone, and a deletion does nothing.
 */
class ImageStorageLocal : ImageStorage {
  override fun getNewUid(): String = UUID.randomUUID().toString()

  override suspend fun upload(storedImage: StoredImage, subFolder: String): String {
    return storedImage.uri.toString()
  }

  override suspend fun delete(imageUrl: String) = Unit
}
