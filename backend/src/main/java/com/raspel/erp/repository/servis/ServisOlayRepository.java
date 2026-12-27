package com.raspel.erp.repository.servis;

import com.raspel.erp.entity.servis.ServisOlay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ServisOlayRepository extends JpaRepository<ServisOlay, Long> {

    List<ServisOlay> findByIsEmriIdOrderByOlusturmaTarihiAscIdAsc(Long isEmriId);
}
