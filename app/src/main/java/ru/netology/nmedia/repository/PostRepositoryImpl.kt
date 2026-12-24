package ru.netology.nmedia.repository

import androidx.paging.ExperimentalPagingApi
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import ru.netology.nmedia.api.PostApi
import ru.netology.nmedia.dao.PostDao
import ru.netology.nmedia.dao.PostRemoteKeyDao
import ru.netology.nmedia.db.AppDb
import ru.netology.nmedia.dto.Attachment
import ru.netology.nmedia.dto.AttachmentType
import ru.netology.nmedia.dto.Media
import ru.netology.nmedia.dto.Post
import ru.netology.nmedia.entity.PostEntity
import ru.netology.nmedia.error.ApiError
import ru.netology.nmedia.error.AppError
import ru.netology.nmedia.error.NetworkError
import ru.netology.nmedia.error.UnknownError
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PostRepositoryImpl @Inject constructor(
    private val apiService: PostApi,
    private val dao: PostDao,
    postRemoteKeyDao: PostRemoteKeyDao,
    appDb: AppDb,
) : PostRepository {

    @ExperimentalPagingApi
    override val data: Flow<PagingData<Post>> = Pager(
        config = PagingConfig(
            pageSize = 5,
            initialLoadSize = 5,
            enablePlaceholders = false
        ),
        pagingSourceFactory = { dao.getPagingSource() },
        remoteMediator = PostRemoteMediator(
            apiService = apiService,
            postDao = dao,
            postRemoteKeyDao = postRemoteKeyDao,
            appDb = appDb,
        )

    ).flow
        .map { it.map(PostEntity::toPost) }

    override suspend fun getAll() {
        val posts = apiService.getAll()
        dao.insert(posts.map(PostEntity::fromPost))
    }

    override suspend fun save(post: Post, image: File?): Post {
        try {
            val media = image?.let {
                upload(it)
            }
            val postWithAttachment = media?.let {
                post.copy(attachment = Attachment(it.id, AttachmentType.IMAGE))
            } ?: post

            val savedPost = apiService.save(postWithAttachment)
            dao.save(PostEntity.fromPost(savedPost))
            return savedPost
        } catch (e: IOException) {
            e.printStackTrace()
            throw NetworkError
        } catch (e: Exception) {
            e.printStackTrace()
            throw UnknownError
        }
    }

    private suspend fun upload(file: File): Media =
        apiService.upload(
            MultipartBody.Part.createFormData("file", file.name, file.asRequestBody())
        )


    override suspend fun removeById(id: Long) {
        val backup = dao.getById(id)

        try {
            dao.removeById(id)
            apiService.removeById(id)
        } catch (e: Exception) {
            backup?.let { dao.save(it) }
            throw e
        }
    }

    override suspend fun likeById(id: Long) {
        val post = dao.getById(id) ?: return
        val wasLiked = post.likedByMe

        try {
            dao.likeById(id)

            val response = if (wasLiked) {
                apiService.dislikeById(id)
            } else {
                apiService.likeById(id)
            }

            dao.save(PostEntity.fromPost(response))
        } catch (e: IOException) {
            dao.likeById(id)
            throw e
        }
    }

    override suspend fun shareById(id: Long) {
        dao.shareById(id)
    }

    override fun getNewer(id: Long): Flow<Int> = flow {
        while (true) {
            delay(10_000)
            val response = apiService.getNewer(id)
            if (!response.isSuccessful) {
                throw ApiError(response.code(), response.message())
            }
            val body = response.body() ?: throw ApiError(response.code(), response.message())
            dao.insert(body.map { PostEntity.fromPost(it, hidden = true) })
            emit(body.size)
        }
    }
        .catch { e -> throw AppError.from(e) }
        .flowOn(Dispatchers.Default)

    override suspend fun showAll() {
        dao.showAll()
    }
}
