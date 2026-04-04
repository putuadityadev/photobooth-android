package com.photobooth.app.ui.screens.gallery;

import com.photobooth.app.data.repository.MediaRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
@QualifierMetadata
@DaggerGenerated
@Generated(
    value = "dagger.internal.codegen.ComponentProcessor",
    comments = "https://dagger.dev"
)
@SuppressWarnings({
    "unchecked",
    "rawtypes",
    "KotlinInternal",
    "KotlinInternalInJava"
})
public final class GalleryViewModel_Factory implements Factory<GalleryViewModel> {
  private final Provider<MediaRepository> mediaRepositoryProvider;

  public GalleryViewModel_Factory(Provider<MediaRepository> mediaRepositoryProvider) {
    this.mediaRepositoryProvider = mediaRepositoryProvider;
  }

  @Override
  public GalleryViewModel get() {
    return newInstance(mediaRepositoryProvider.get());
  }

  public static GalleryViewModel_Factory create(Provider<MediaRepository> mediaRepositoryProvider) {
    return new GalleryViewModel_Factory(mediaRepositoryProvider);
  }

  public static GalleryViewModel newInstance(MediaRepository mediaRepository) {
    return new GalleryViewModel(mediaRepository);
  }
}
