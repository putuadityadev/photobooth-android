package com.photobooth.app.ui.screens.capture;

import android.content.Context;
import com.photobooth.app.data.repository.AppSettingsRepository;
import com.photobooth.app.data.repository.MediaRepository;
import com.photobooth.app.data.repository.SessionRepository;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata
@QualifierMetadata("dagger.hilt.android.qualifiers.ApplicationContext")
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
public final class CaptureViewModel_Factory implements Factory<CaptureViewModel> {
  private final Provider<Context> contextProvider;

  private final Provider<SessionRepository> sessionRepositoryProvider;

  private final Provider<MediaRepository> mediaRepositoryProvider;

  private final Provider<AppSettingsRepository> appSettingsRepositoryProvider;

  public CaptureViewModel_Factory(Provider<Context> contextProvider,
      Provider<SessionRepository> sessionRepositoryProvider,
      Provider<MediaRepository> mediaRepositoryProvider,
      Provider<AppSettingsRepository> appSettingsRepositoryProvider) {
    this.contextProvider = contextProvider;
    this.sessionRepositoryProvider = sessionRepositoryProvider;
    this.mediaRepositoryProvider = mediaRepositoryProvider;
    this.appSettingsRepositoryProvider = appSettingsRepositoryProvider;
  }

  @Override
  public CaptureViewModel get() {
    return newInstance(contextProvider.get(), sessionRepositoryProvider.get(), mediaRepositoryProvider.get(), appSettingsRepositoryProvider.get());
  }

  public static CaptureViewModel_Factory create(Provider<Context> contextProvider,
      Provider<SessionRepository> sessionRepositoryProvider,
      Provider<MediaRepository> mediaRepositoryProvider,
      Provider<AppSettingsRepository> appSettingsRepositoryProvider) {
    return new CaptureViewModel_Factory(contextProvider, sessionRepositoryProvider, mediaRepositoryProvider, appSettingsRepositoryProvider);
  }

  public static CaptureViewModel newInstance(Context context, SessionRepository sessionRepository,
      MediaRepository mediaRepository, AppSettingsRepository appSettingsRepository) {
    return new CaptureViewModel(context, sessionRepository, mediaRepository, appSettingsRepository);
  }
}
