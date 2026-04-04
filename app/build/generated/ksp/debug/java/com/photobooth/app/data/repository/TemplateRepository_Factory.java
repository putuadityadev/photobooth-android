package com.photobooth.app.data.repository;

import com.photobooth.app.data.db.PhotoTemplateDao;
import dagger.internal.DaggerGenerated;
import dagger.internal.Factory;
import dagger.internal.QualifierMetadata;
import dagger.internal.ScopeMetadata;
import javax.annotation.processing.Generated;
import javax.inject.Provider;

@ScopeMetadata("javax.inject.Singleton")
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
public final class TemplateRepository_Factory implements Factory<TemplateRepository> {
  private final Provider<PhotoTemplateDao> daoProvider;

  public TemplateRepository_Factory(Provider<PhotoTemplateDao> daoProvider) {
    this.daoProvider = daoProvider;
  }

  @Override
  public TemplateRepository get() {
    return newInstance(daoProvider.get());
  }

  public static TemplateRepository_Factory create(Provider<PhotoTemplateDao> daoProvider) {
    return new TemplateRepository_Factory(daoProvider);
  }

  public static TemplateRepository newInstance(PhotoTemplateDao dao) {
    return new TemplateRepository(dao);
  }
}
