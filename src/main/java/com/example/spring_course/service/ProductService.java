package com.example.spring_course.service;

import com.example.spring_course.controller.model.request.ProductRequest;
import com.example.spring_course.controller.model.response.ProductResponse;
import com.example.spring_course.kafka.model.ProductEvent;
import com.example.spring_course.kafka.model.ProductEventType;
import com.example.spring_course.repository.ProductMongoRepository;
import com.example.spring_course.repository.model.Product;
import com.example.spring_course.repository.model.ProductDocument;
import com.example.spring_course.service.mapper.ProductMongoMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Service
public class ProductService {

    private final ProductMongoRepository repository;
    private final ProductMongoMapper mapper;
    private final ApplicationEventPublisher eventPublisher;

    public ProductService(ProductMongoRepository repository, ProductMongoMapper mapper, ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.mapper = mapper;
        this.eventPublisher = eventPublisher;
    }

    public ProductResponse create(ProductRequest request) {

        ProductDocument document = mapper.toDocument(request);
        ProductDocument saved = repository.save(document);
        publishProductEvent(ProductEventType.CREATED, saved);
        return mapper.toResponse(saved);
    }

    public List<ProductResponse> findAll() {
        return repository.findAll()
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    @Cacheable(value = "products", key = "#id")
    public ProductResponse findById(String id) {
        ProductDocument document = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND,"Product not found: " + id));
        return mapper.toResponse(document);
    }

    @CachePut(value = "products", key = "#id")
    public ProductResponse update(String id, ProductRequest request) {
        ProductDocument document = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException( NOT_FOUND, "Product not found: " + id));
        document.setName(request.name());
        document.setDescription(request.description());
        document.setPrice(request.price());
        document.setCategory(request.category());
        document.setBrand(request.brand());
        document.setTechnicalDetails(request.technicalDetails());
        ProductDocument updated = repository.save(document);
        publishProductEvent(ProductEventType.UPDATED, updated);

        return mapper.toResponse(updated);
    }

    @CacheEvict(value = "products", key = "#id")
    public void delete(String id) {
        repository.findById(id)
                .ifPresent(product -> {
                    repository.delete(product);
                    publishProductEvent(ProductEventType.DELETED, product);
                });
    }

    public List<ProductResponse> findByCategory(String category) {
        return repository.findByCategory(category)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    public List<ProductResponse> searchByName(String name) {
        return repository.findByNameContainingIgnoreCase(name)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    private void publishProductEvent(ProductEventType eventType, ProductDocument product) {
        ProductEvent event = new ProductEvent(
                UUID.randomUUID(),
                eventType,
                Instant.now(),
                product.getId(),
                product.getName(),
                product.getCategory(),
                product.getPrice()
        );

        // Evento applicativo interno: il publisher Kafka lo inoltra soltanto dopo il commit.
        eventPublisher.publishEvent(event);
    }
}
