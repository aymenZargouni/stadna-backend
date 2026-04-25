package tn.stadna.project.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // Serve uploaded audio files from the absolute uploads directory
        String userDir = System.getProperty("user.dir");
        String uploadPath = userDir + File.separator + "uploads" + File.separator;
        
        // Convert backslashes to forward slashes for URI-style location if needed
        String location = "file:" + uploadPath.replace("\\", "/");
        if (!location.endsWith("/")) {
            location += "/";
        }
        
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations(location)
                .setCachePeriod(0);
    }
}
