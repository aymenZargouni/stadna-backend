package tn.stadna.project.services.userServices;

import java.util.List;

public class FaceEnrollRequest {

    private List<Double> descriptor;

    public List<Double> getDescriptor() {
        return descriptor;
    }

    public void setDescriptor(List<Double> descriptor) {
        this.descriptor = descriptor;
    }
}
