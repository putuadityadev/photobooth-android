package com.photobooth.app.di;

import com.photobooth.app.data.db.AppDatabase;
import com.photobooth.app.data.db.BoothSessionDao;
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
public final class AppModule_ProvideBoothSessionDaoFactory implements Factory<BoothSessionDao> {
  private final Provider<AppDatabase> dbProvider;

  public AppModule_ProvideBoothSessionDaoFactory(Provider<AppDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public BoothSessionDao get() {
    return provideBoothSessionDao(dbProvider.get());
  }

  public static AppModule_ProvideBoothSessionDaoFactory create(Provider<AppDatabase> dbProvider) {
    return new AppModule_ProvideBoothSessionDaoFactory(dbProvider);
  }

  public static BoothSessionDao provideBoothSessionDao(AppDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.provideBoothSessionDao(db));
  }
}
