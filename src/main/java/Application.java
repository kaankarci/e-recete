import controller.PrescriptionController;
import dao.PrescriptionRepository;
import entity.Prescription;
import exception.GlobalExceptionHandler;
import model.mapper.PrescriptionMapper;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import service.impl.PrescriptionServiceImpl;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackageClasses = {PrescriptionController.class, PrescriptionServiceImpl.class,
        GlobalExceptionHandler.class, PrescriptionMapper.class})
@AutoConfigurationPackage(basePackageClasses = {Prescription.class, PrescriptionRepository.class})
@EntityScan(basePackageClasses = Prescription.class)
@EnableJpaRepositories(basePackageClasses = PrescriptionRepository.class)
public class Application {
    public static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
