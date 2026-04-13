package tn.stadna.project.services.storeServices;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tn.stadna.project.entities.store.Category;
import tn.stadna.project.entities.store.Product;
import tn.stadna.project.repository.store.CategoryRepo;
import tn.stadna.project.repository.store.ProductRepo;

import java.util.List;
@Service
public class ICategoryServiceImp implements ICategorService{
    @Autowired
    private CategoryRepo CategoryRepository;

    @Override
    public Category addCategory(Category cat) {
        return CategoryRepository.save(cat);
    }

    @Override
    public Category updateCategory(Category o) {
        return CategoryRepository.save(o);
    }

    @Override
    public void deleteCategory(Long id) {
        CategoryRepository.deleteById(id);
    }

    @Override
    public List<Category> getAllCategories() {
        return CategoryRepository.findAll();
    }

    @Override
    public Category getCategoryById(Long id) {
        return CategoryRepository.findById(id).orElse(null);
    }

}
