package com.photobooth.app.ui.screens.editor;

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
public final class LayoutEditorViewModel_Factory implements Factory<LayoutEditorViewModel> {
  private final Provider<TemplateRepository> templateRepositoryProvider;

  public LayoutEditorViewModel_Factory(Provider<TemplateRepository> templateRepositoryProvider) {
    this.templateRepositoryProvider = templateRepositoryProvider;
  }

  @Override
  public LayoutEditorViewModel get() {
    return newInstance(templateRepositoryProvider.get());
  }

  public static LayoutEditorViewModel_Factory create(
      Provider<TemplateRepository> templateRepositoryProvider) {
    return new LayoutEditorViewModel_Factory(templateRepositoryProvider);
  }

  public static LayoutEditorViewModel newInstance(TemplateRepository templateRepository) {
    return new LayoutEditorViewModel(templateRepository);
  }
}
