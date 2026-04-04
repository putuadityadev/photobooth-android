package com.photobooth.app.di;

import com.photobooth.app.data.db.AppDatabase;
import com.photobooth.app.data.db.MediaItemDao;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.Preconditions;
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
public final class AppModule_ProvideMediaItemDaoFactory implements Factory<MediaItemDao> {
  private final Provider<AppDatabase> dbProvider;

  public AppModule_ProvideMediaItemDaoFactory(Provider<AppDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public MediaItemDao get() {
    return provideMediaItemDao(dbProvider.get());
  }

  public static AppModule_ProvideMediaItemDaoFactory create(Provider<AppDatabase> dbProvider) {
    return new AppModule_ProvideMediaItemDaoFactory(dbProvider);
  }

  public static MediaItemDao provideMediaItemDao(AppDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.provideMediaItemDao(db));
  }
}
