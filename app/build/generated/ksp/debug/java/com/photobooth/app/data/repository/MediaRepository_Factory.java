package com.photobooth.app.data.repository;

import android.content.Context;
import com.photobooth.app.data.db.MediaItemDao;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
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
public final class MediaRepository_Factory implements Factory<MediaRepository> {
  private final Provider<Context> contextProvider;

  private final Provider<MediaItemDao> daoProvider;

  public MediaRepository_Factory(Provider<Context> contextProvider,
      Provider<MediaItemDao> daoProvider) {
    this.contextProvider = contextProvider;
    this.daoProvider = daoProvider;
  }

  @Override
  public MediaRepository get() {
    return newInstance(contextProvider.get(), daoProvider.get());
  }

  public static MediaRepository_Factory create(Provider<Context> contextProvider,
      Provider<MediaItemDao> daoProvider) {
    return new MediaRepository_Factory(contextProvider, daoProvider);
  }

  public static MediaRepository newInstance(Context context, MediaItemDao dao) {
    return new MediaRepository(context, dao);
  }
}
