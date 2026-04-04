package com.photobooth.app.di;

import com.photobooth.app.data.db.AppDatabase;
import com.photobooth.app.data.db.PhotoTemplateDao;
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
public final class AppModule_ProvidePhotoTemplateDaoFactory implements Factory<PhotoTemplateDao> {
  private final Provider<AppDatabase> dbProvider;

  public AppModule_ProvidePhotoTemplateDaoFactory(Provider<AppDatabase> dbProvider) {
    this.dbProvider = dbProvider;
  }

  @Override
  public PhotoTemplateDao get() {
    return providePhotoTemplateDao(dbProvider.get());
  }

  public static AppModule_ProvidePhotoTemplateDaoFactory create(Provider<AppDatabase> dbProvider) {
    return new AppModule_ProvidePhotoTemplateDaoFactory(dbProvider);
  }

  public static PhotoTemplateDao providePhotoTemplateDao(AppDatabase db) {
    return Preconditions.checkNotNullFromProvides(AppModule.INSTANCE.providePhotoTemplateDao(db));
  }
}
