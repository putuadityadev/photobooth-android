package com.photobooth.app.ui.screens.settings;

import com.photobooth.app.data.repository.AppSettingsRepository;
import com.photobooth.app.data.repository.SessionRepository;
import com.photobooth.app.data.repository.TemplateRepository;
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
public final class SettingsViewModel_Factory implements Factory<SettingsViewModel> {
  private final Provider<SessionRepository> sessionRepositoryProvider;

  private final Provider<TemplateRepository> templateRepositoryProvider;

  private final Provider<AppSettingsRepository> appSettingsRepositoryProvider;

  public SettingsViewModel_Factory(Provider<SessionRepository> sessionRepositoryProvider,
      Provider<TemplateRepository> templateRepositoryProvider,
      Provider<AppSettingsRepository> appSettingsRepositoryProvider) {
    this.sessionRepositoryProvider = sessionRepositoryProvider;
    this.templateRepositoryProvider = templateRepositoryProvider;
    this.appSettingsRepositoryProvider = appSettingsRepositoryProvider;
  }

  @Override
  public SettingsViewModel get() {
    return newInstance(sessionRepositoryProvider.get(), templateRepositoryProvider.get(), appSettingsRepositoryProvider.get());
  }

  public static SettingsViewModel_Factory create(
      Provider<SessionRepository> sessionRepositoryProvider,
      Provider<TemplateRepository> templateRepositoryProvider,
      Provider<AppSettingsRepository> appSettingsRepositoryProvider) {
    return new SettingsViewModel_Factory(sessionRepositoryProvider, templateRepositoryProvider, appSettingsRepositoryProvider);
  }

  public static SettingsViewModel newInstance(SessionRepository sessionRepository,
      TemplateRepository templateRepository, AppSettingsRepository appSettingsRepository) {
    return new SettingsViewModel(sessionRepository, templateRepository, appSettingsRepository);
  }
}
