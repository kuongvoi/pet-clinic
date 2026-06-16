package org.springframework.samples.petclinic.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectRetrievalFailureException;
import org.springframework.samples.petclinic.model.Pet;
import org.springframework.samples.petclinic.model.Vet;
import org.springframework.samples.petclinic.model.Visit;
import org.springframework.samples.petclinic.repository.VetRepository;
import org.springframework.samples.petclinic.repository.VisitRepository;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VisitServiceTests {

    @Mock
    private VisitRepository visitRepository;

    @Mock
    private VetRepository vetRepository;

    @InjectMocks
    private ClinicServiceImpl clinicService;

    // ── helpers ────────────────────────────────────────────────────────────────

    private Visit buildVisit(Integer vetId) {
        Visit visit = new Visit();
        visit.setDate(LocalDate.now());
        visit.setDescription("checkup");

        Pet pet = new Pet();
        pet.setId(1);
        visit.setPet(pet);

        if (vetId != null) {
            Vet vet = new Vet();
            vet.setId(vetId);
            visit.setVet(vet);
        }
        return visit;
    }

    private Vet buildVet(int id, String firstName, String lastName) {
        Vet vet = new Vet();
        vet.setId(id);
        vet.setFirstName(firstName);
        vet.setLastName(lastName);
        return vet;
    }

    // ── saveVisit ──────────────────────────────────────────────────────────────

    @Test
    void saveVisit_withVetId_loadsFullVetAndSaves() {
        Visit visit = buildVisit(2);
        Vet fullVet = buildVet(2, "James", "Carter");

        when(vetRepository.findById(2)).thenReturn(fullVet);

        clinicService.saveVisit(visit);

        ArgumentCaptor<Visit> captor = ArgumentCaptor.forClass(Visit.class);
        verify(visitRepository).save(captor.capture());

        Visit saved = captor.getValue();
        assertThat(saved.getVet()).isNotNull();
        assertThat(saved.getVet().getId()).isEqualTo(2);
        assertThat(saved.getVet().getFirstName()).isEqualTo("James");
    }

    @Test
    void saveVisit_withoutVet_savesVisitWithNullVet() {
        Visit visit = buildVisit(null);

        clinicService.saveVisit(visit);

        ArgumentCaptor<Visit> captor = ArgumentCaptor.forClass(Visit.class);
        verify(visitRepository).save(captor.capture());
        assertThat(captor.getValue().getVet()).isNull();

        // vetRepository không được gọi khi không có vetId
        verify(vetRepository, never()).findById(anyInt());
    }

    @Test
    void saveVisit_withNonExistentVetId_throwsObjectRetrievalFailureException() {
        Visit visit = buildVisit(99);
        when(vetRepository.findById(99)).thenReturn(null);

        assertThrows(ObjectRetrievalFailureException.class, () -> clinicService.saveVisit(visit));

        verify(visitRepository, never()).save(any());
    }

    @Test
    void saveVisit_vetIdSet_replacesShallowVetWithFullEntityFromRepository() {
        // Mapper chỉ set vet.id (shallow object), service phải load lại từ DB
        Visit visit = buildVisit(3);
        Vet fullVet = buildVet(3, "Linda", "Douglas");

        when(vetRepository.findById(3)).thenReturn(fullVet);

        clinicService.saveVisit(visit);

        ArgumentCaptor<Visit> captor = ArgumentCaptor.forClass(Visit.class);
        verify(visitRepository).save(captor.capture());

        // Vet được thay bằng object đầy đủ từ repository (không phải shallow object ban đầu)
        assertThat(captor.getValue().getVet()).isSameAs(fullVet);
    }

    @Test
    void saveVisit_withVetId_callsVetRepositoryExactlyOnce() {
        Visit visit = buildVisit(1);
        when(vetRepository.findById(1)).thenReturn(buildVet(1, "Helen", "Leary"));

        clinicService.saveVisit(visit);

        verify(vetRepository, times(1)).findById(1);
        verify(visitRepository, times(1)).save(any(Visit.class));
    }
}
