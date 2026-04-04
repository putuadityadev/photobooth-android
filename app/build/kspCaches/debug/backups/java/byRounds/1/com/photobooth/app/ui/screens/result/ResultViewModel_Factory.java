package com.photobooth.app.ui.screens.result;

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
public final class ResultViewModel_Factory implements Factory<ResultViewModel> {
  private final Provider<MediaRepository> mediaRepositoryProvider;

  public ResultViewModel_Factory(Provider<MediaRepository> mediaRepositoryProvider) {
    this.mediaRepositoryProvider = mediaRepositoryProvider;
  }

  @Override
  public ResultViewModel get() {
    return newInstance(mediaRepositoryProvider.get());
  }

  public static ResultViewModel_Factory create(Provider<MediaRepository> mediaRepositoryProvider) {
    return new ResultViewModel_Factory(mediaRepositoryProvider);
  }

  public static ResultViewModel newInstance(MediaRepository mediaRepository) {
    return new ResultViewModel(mediaRepository);
  }
}
