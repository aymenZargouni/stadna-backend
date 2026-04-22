package tn.stadna.project.services.storeServices;

import tn.stadna.project.entities.store.Category;

import java.util.List;

public interface ICategorService {
    Category addCategory(Category cat);
    Category updateCategory(Category cat);
    void deleteCategory(Long id);
    List<Category> getAllCategories();
    Category getCategoryById(Long id);

}
