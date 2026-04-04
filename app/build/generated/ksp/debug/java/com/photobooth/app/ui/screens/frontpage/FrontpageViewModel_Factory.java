package com.photobooth.app.ui.screens.frontpage;

import com.photobooth.app.data.repository.SessionRepository;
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
public final class FrontpageViewModel_Factory implements Factory<FrontpageViewModel> {
  private final Provider<SessionRepository> sessionRepositoryProvider;

  public FrontpageViewModel_Factory(Provider<SessionRepository> sessionRepositoryProvider) {
    this.sessionRepositoryProvider = sessionRepositoryProvider;
  }

  @Override
  public FrontpageViewModel get() {
    return newInstance(sessionRepositoryProvider.get());
  }

  public static FrontpageViewModel_Factory create(
      Provider<SessionRepository> sessionRepositoryProvider) {
    return new FrontpageViewModel_Factory(sessionRepositoryProvider);
  }

  public static FrontpageViewModel newInstance(SessionRepository sessionRepository) {
    return new FrontpageViewModel(sessionRepository);
  }
}
