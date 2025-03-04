package com.ibas.brta.vehims.vehicle.service;

import com.ibas.brta.vehims.configurations.repository.CommonRepository;
import com.ibas.brta.vehims.exception.BadRequestException;
import com.ibas.brta.vehims.iservice.IRegistrationApplication;
import com.ibas.brta.vehims.common.payload.response.PagedResponse;
import com.ibas.brta.vehims.userManagement.model.SUser;
import com.ibas.brta.vehims.userManagement.repository.SUserRepository;
import com.ibas.brta.vehims.vehicle.dao.VehicleDao;
import com.ibas.brta.vehims.vehicle.payload.request.ApplicationFilterRequest;
import com.ibas.brta.vehims.vehicle.payload.request.VehicleRegReportFilterRequest;
import com.ibas.brta.vehims.vehicle.payload.response.RegistrationApplicationResponse;
import com.ibas.brta.vehims.projection.RegistrationApplications;
import com.ibas.brta.vehims.vehicle.payload.response.VehRegistrationApplicationDTO;
import com.ibas.brta.vehims.vehicle.repository.RegistrationApplicationRepository;
import com.ibas.brta.vehims.util.AppConstants;
import com.ibas.brta.vehims.util.FilterModelMapper;
import com.ibas.brta.vehims.util.Utils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.expression.ParseException;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 *
 * @author ashshakur.rahaman
 */

@Slf4j
@Service
public class RegistrationApplicationService implements IRegistrationApplication {
    @Autowired
    RegistrationApplicationRepository applicationRepository;

    @Autowired
    CommonRepository commonRepository;

    @Autowired
    VehicleDao vehicleDao;

    @Autowired
    SUserRepository sUserRepository;

    @Override
    public PagedResponse<RegistrationApplicationResponse> searchVehRegApplications(int page, int size,
            String serviceRequestNo, String chassisNumber, String engineNumber, String nid, String mobile,
            Date applicationDate, Long userId) {

        validatePageNumberAndSize(page, size);

        Long applicationStatusId = 29L;

        // Retrieve
        Pageable pageable = PageRequest.of(page, size);

        Long orgId = Utils.getLoggedInOrgId();

        Page<RegistrationApplications> records = applicationRepository.searchVehRegApplications(serviceRequestNo,
                chassisNumber, engineNumber, nid, mobile, applicationDate, orgId, userId, pageable);

        if (records.getNumberOfElements() == 0) {
            return new PagedResponse<>(Collections.emptyList(), records.getNumber(),
                    records.getSize(), records.getTotalElements(), records.getTotalPages(), records.isLast());
        }

        // Map Responses with all information
        List<RegistrationApplicationResponse> responseData = records.map(record -> {
            return FilterModelMapper.ProjectionToResponse(record);
        }).getContent();

        return new PagedResponse<>(responseData, records.getNumber(),
                records.getSize(), records.getTotalElements(), records.getTotalPages(), records.isLast());
    }

    public PagedResponse<RegistrationApplicationResponse> searchVehRegApplicationsForApproval(int page, int size,
                                                                                   String serviceRequestNo, String chassisNumber, String engineNumber, String nid, String mobile,
                                                                                   Date applicationDate, Long userId) {

        validatePageNumberAndSize(page, size);

        Long applicationStatusId = 29L;

        Long inspectorId = null;

        Optional<SUser> user = sUserRepository.findById(userId);

        if (user.isPresent()) {
            if (user.get().getLoggedInRoleId() == 17) {
                inspectorId = userId;
            }
        }

        // Retrieve
        Pageable pageable = PageRequest.of(page, size);

        Long orgId = Utils.getLoggedInOrgId();

        Page<RegistrationApplications> records;

        if (inspectorId != null) {
            log.info("inspectorId is not null");
            records = applicationRepository.searchVehRegApplicationsForInspector(serviceRequestNo,
                    chassisNumber, engineNumber, nid, mobile, applicationDate, orgId, applicationStatusId, inspectorId, pageable);
        } else {
            log.info("inspectorId is null");
            records = applicationRepository.searchVehRegApplicationsForApproval(serviceRequestNo,
                    chassisNumber, engineNumber, nid, mobile, applicationDate, orgId, applicationStatusId, pageable);
        }

//        Page<RegistrationApplications> records = applicationRepository.searchVehRegApplicationsForApproval(serviceRequestNo,
//                chassisNumber, engineNumber, nid, mobile, applicationDate, orgId, applicationStatusId, pageable);

        if (records.getNumberOfElements() == 0) {
            return new PagedResponse<>(Collections.emptyList(), records.getNumber(),
                    records.getSize(), records.getTotalElements(), records.getTotalPages(), records.isLast());
        }

        // Map Responses with all information
        List<RegistrationApplicationResponse> responseData = records.map(record -> {
            return FilterModelMapper.ProjectionToResponse(record);
        }).getContent();

        return new PagedResponse<>(responseData, records.getNumber(),
                records.getSize(), records.getTotalElements(), records.getTotalPages(), records.isLast());
    }

    public PagedResponse<VehRegistrationApplicationDTO> searchVehRegApplicationsForMvi(int page, int size, ApplicationFilterRequest filters) {

        Utils.validatePageNumberAndSize(page, size);

        // Retrieve
        Pageable pageable = PageRequest.of(page, size);

        Long orgId = Utils.getLoggedInOrgId();

        log.info("orgId================== {}", orgId);

        filters.setOrgId(orgId);

//        roleURepository.findBy

        //dl_exam_submission
        Long permissionId = 68L;

//        LocalDate applicationDateLocal = LocalDate.from(applicationDate.toInstant());

//        System.out.println("Application Date: " + applicationDate + ", Type: " + (applicationDate != null ? applicationDate.getClass() : "null"));

//        Page<DrivingLicenseApplicationDto> records = drivingLicenseRepository.searchDrivingLicenseApplications(
        Page<VehRegistrationApplicationDTO> records = vehicleDao.searchVehRegApplicationsForMvi(pageable, filters);

        Long count = 1L;
        for (VehRegistrationApplicationDTO record : records.getContent()) {
            record.setSl(count);
            count++;
        }

        if (records.getNumberOfElements() == 0) {
            return new PagedResponse<>(Collections.emptyList(), records.getNumber(),
                    records.getSize(), records.getTotalElements(), records.getTotalPages(), records.isLast());
        }

        return new PagedResponse<>(records.stream().toList(), records.getNumber(),
                records.getSize(), records.getTotalElements(), records.getTotalPages(), records.isLast());
    }

    private void validatePageNumberAndSize(int page, int size) {
        if (page < 0) {
            throw new BadRequestException("Page number cannot be less than zero.");
        }

        if (size > AppConstants.MAX_PAGE_SIZE) {
            throw new BadRequestException("Page size must not be greater than " + AppConstants.MAX_PAGE_SIZE);
        }
    }

    public Object getVehicleRegistrationReport(VehicleRegReportFilterRequest request) {
        Map<String, Object> customArray = new HashMap<>();

        Long orgId = request.getOrgId();
        Long vehicleTypeId = request.getVehicleTypeId();
        Long ownerTypeId = request.getOwnerTypeId();
        String applicationDate = null;

        log.info("request.getApplicationDate() ---> {}", request.getApplicationDate());

        if (!request.getApplicationDate().isEmpty()) {
            applicationDate = request.getApplicationDate();
        }

        Long serviceId = 14L;
        Long applicationStatusId;

        applicationStatusId = commonRepository.getStatusIdByStatusCode("vehicle_app_draft");
        Long draftedApplications = applicationRepository.getVehicleRegistrationReport(serviceId, applicationStatusId, orgId, vehicleTypeId, ownerTypeId, applicationDate);
        customArray.put("draftedApplications", draftedApplications);

        applicationStatusId = commonRepository.getStatusIdByStatusCode("vehicle_app_pending");
        Long submittedForInspection = applicationRepository.getVehicleRegistrationReport(serviceId, applicationStatusId, orgId, vehicleTypeId, ownerTypeId, applicationDate);
        customArray.put("submittedForInspection", submittedForInspection);

        applicationStatusId = commonRepository.getStatusIdByStatusCode("vehicle_app_primary_rejected");
        Long inspectionApproved = applicationRepository.getVehicleRegistrationReport(serviceId, applicationStatusId, orgId, vehicleTypeId, ownerTypeId, applicationDate);
        customArray.put("inspectionApproved", inspectionApproved);

        applicationStatusId = commonRepository.getStatusIdByStatusCode("vehicle_app_primary_rejected");
        Long inspectionRejected = applicationRepository.getVehicleRegistrationReport(serviceId, applicationStatusId, orgId, vehicleTypeId, ownerTypeId, applicationDate);
        customArray.put("inspectionRejected", inspectionRejected);

        applicationStatusId = commonRepository.getStatusIdByStatusCode("vehicle_app_final_submitted");
        Long applicationForRegistrations = applicationRepository.getVehicleRegistrationReport(serviceId, applicationStatusId, orgId, vehicleTypeId, ownerTypeId, applicationDate);
        customArray.put("applicationForRegistrations", applicationForRegistrations);

        applicationStatusId = commonRepository.getStatusIdByStatusCode("vehicle_app_final_approved");
        Long registeredVehicles = applicationRepository.getVehicleRegistrationReport(serviceId, applicationStatusId, orgId, vehicleTypeId, ownerTypeId, applicationDate);
        customArray.put("registeredVehicles", registeredVehicles);

        applicationStatusId = commonRepository.getStatusIdByStatusCode("vehicle_app_final_rejected");
        Long vehicleRegistrationRejected = applicationRepository.getVehicleRegistrationReport(serviceId, applicationStatusId, orgId, vehicleTypeId, ownerTypeId, applicationDate);
        customArray.put("vehicleRegistrationRejected", vehicleRegistrationRejected);

        return customArray;
    }
}
