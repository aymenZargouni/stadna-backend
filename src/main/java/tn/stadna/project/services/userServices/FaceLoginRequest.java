package tn.stadna.project.services.userServices;

import java.util.List;

public class FaceLoginRequest {

    private String username;
    private List<Double> descriptor;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public List<Double> getDescriptor() {
        return descriptor;
    }

    public void setDescriptor(List<Double> descriptor) {
        this.descriptor = descriptor;
    }
}
