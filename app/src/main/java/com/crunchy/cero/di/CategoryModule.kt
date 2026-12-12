package com.crunchy.cero.di

import com.crunchy.cero.services.category.CategoryResolver
import com.crunchy.cero.services.category.MediaPipeTextEmbeddingEngine
import com.crunchy.cero.services.category.RoomCategoryMemory
import com.crunchy.cero.services.category.SemanticCategorizer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@InstallIn(SingletonComponent::class)
@Module
class CategoryModule {

    @Provides
    @Singleton
    fun provideCategoryResolver(memory: RoomCategoryMemory, engine: MediaPipeTextEmbeddingEngine): CategoryResolver =
        CategoryResolver(memory, SemanticCategorizer(engine))
}
