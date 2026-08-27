package com.example.booking.service.impl;

import com.example.booking.dto.resource.ResourceCreateRequest;
import com.example.booking.dto.resource.ResourceResponse;
import com.example.booking.dto.resource.ResourceUpdateRequest;
import com.example.booking.entity.Resource;
import com.example.booking.exception.ResourceNotFoundException;
import com.example.booking.mapper.ResourceMapper;
import com.example.booking.repository.ResourceRepository;
import com.example.booking.service.ResourceService;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ResourceServiceImpl implements ResourceService {

    private final ResourceRepository repo;

    public ResourceServiceImpl(ResourceRepository repo) {
        this.repo = repo;
    }

    @Override
    @Transactional
    public ResourceResponse create(ResourceCreateRequest request) {
        Resource resource = new Resource();
        resource.setName(request.name());
        resource.setDescription(request.description());
        resource.setType(request.type());
        resource.setPrice(request.price());
        resource.setAvailable(request.available());

        return ResourceMapper.toResponse(repo.save(resource));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ResourceResponse> list(Pageable pageable) {
        return repo.findAll(pageable).map(ResourceMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public ResourceResponse get(Long id) {
        return ResourceMapper.toResponse(
                repo.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException("Resource not found: " + id))
        );
    }

    @Override
    @Transactional
    public ResourceResponse update(Long id, ResourceUpdateRequest request) {
        Resource resource = repo.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Resource not found: " + id));

        resource.setName(request.name());
        resource.setDescription(request.description());
        resource.setType(request.type());
        resource.setPrice(request.price());
        resource.setAvailable(request.available());

        return ResourceMapper.toResponse(repo.save(resource));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Resource resource = repo.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Resource not found: " + id));

        repo.delete(resource);
    }
}
