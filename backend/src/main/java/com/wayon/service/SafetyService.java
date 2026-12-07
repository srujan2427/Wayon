package com.wayon.service;

import com.wayon.dto.ProfileSafetyDtos;
import com.wayon.entity.TrustedContact;
import com.wayon.entity.User;
import com.wayon.exception.ApiException;
import com.wayon.repository.TrustedContactRepository;
import com.wayon.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SafetyService {

    private static final int MAX_TRUSTED_CONTACTS = 5;

    private final TrustedContactRepository contactRepository;
    private final UserRepository userRepository;

    public SafetyService(TrustedContactRepository contactRepository, UserRepository userRepository) {
        this.contactRepository = contactRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ProfileSafetyDtos.TrustedContactDto> listContacts(Long userId) {
        return contactRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(ProfileSafetyDtos.TrustedContactDto::from)
                .toList();
    }

    @Transactional
    public ProfileSafetyDtos.TrustedContactDto addContact(Long userId, ProfileSafetyDtos.TrustedContactRequest req) {
        if (contactRepository.countByUserId(userId) >= MAX_TRUSTED_CONTACTS) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "MAX_CONTACTS_REACHED",
                    "You can save up to " + MAX_TRUSTED_CONTACTS + " trusted contacts.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User not found."));

        String phone = PhoneUtils.normalizeIndianMobile(req.phone());
        TrustedContact tc = new TrustedContact();
        tc.setUser(user);
        tc.setName(req.name().trim());
        tc.setPhone(phone);
        tc.setRelationship(req.relationship().trim());
        return ProfileSafetyDtos.TrustedContactDto.from(contactRepository.save(tc));
    }

    @Transactional
    public ProfileSafetyDtos.TrustedContactDto updateContact(
            Long userId, Long contactId, ProfileSafetyDtos.TrustedContactRequest req) {
        TrustedContact tc = contactRepository.findByIdAndUserId(contactId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CONTACT_NOT_FOUND",
                        "Trusted contact not found."));
        tc.setName(req.name().trim());
        tc.setPhone(PhoneUtils.normalizeIndianMobile(req.phone()));
        tc.setRelationship(req.relationship().trim());
        return ProfileSafetyDtos.TrustedContactDto.from(contactRepository.save(tc));
    }

    @Transactional
    public void deleteContact(Long userId, Long contactId) {
        TrustedContact tc = contactRepository.findByIdAndUserId(contactId, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CONTACT_NOT_FOUND",
                        "Trusted contact not found."));
        contactRepository.delete(tc);
    }
}
