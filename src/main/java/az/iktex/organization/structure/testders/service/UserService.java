package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.entity.Passport;
import az.iktex.organization.structure.testders.entity.User;
import az.iktex.organization.structure.testders.enums.Gender;
import az.iktex.organization.structure.testders.mapper.PassportMapper;
import az.iktex.organization.structure.testders.mapper.UserMapper;
import az.iktex.organization.structure.testders.repository.PassportRepository;
import az.iktex.organization.structure.testders.repository.UserRepository;
import az.iktex.organization.structure.testders.request.PassportRequest;
import az.iktex.organization.structure.testders.request.UserRequest;
import az.iktex.organization.structure.testders.response.PassportResponse;
import az.iktex.organization.structure.testders.response.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PassportRepository passportRepository;
    private final UserMapper userMapper;
    private final PassportMapper passportMapper;

    @Transactional(propagation = Propagation.REQUIRED)
    public UserResponse create(UserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new AlreadyExistsException(ErrorCode.USER_EMAIL_EXISTS, request.email());
        }
        User user = userMapper.toEntity(request);
        return userMapper.toResponse(userRepository.save(user));
    }

    public UserResponse getById(Long id) {
        return userMapper.toResponse(findUserWithPassport(id));
    }

    public UserResponse getByEmail(String email) {
        User user = userRepository.findByEmailWithPassport(email)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND, email));
        return userMapper.toResponse(user);
    }

    public List<UserResponse> getAll(Gender gender) {
        List<User> users = gender == null
                ? userRepository.findAllWithPassport()
                : userRepository.findAllByGenderWithPassport(gender);
        return userMapper.toResponseList(users);
    }

    public List<UserResponse> getWithoutPassport() {
        return userMapper.toResponseList(userRepository.findByPassportIsNull());
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public UserResponse update(Long id, UserRequest request) {
        User user = findUserWithPassport(id);
        if (userRepository.existsByEmailAndIdNot(request.email(), id)) {
            throw new AlreadyExistsException(ErrorCode.USER_EMAIL_USED, request.email());
        }
        userMapper.updateEntity(request, user);
        return userMapper.toResponse(user);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void delete(Long id) {
        userRepository.delete(findUserWithPassport(id));
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public PassportResponse addPassport(Long userId, PassportRequest request) {
        User user = findUserWithPassport(userId);
        if (user.getPassport() != null) {
            throw new AlreadyExistsException(ErrorCode.USER_PASSPORT_EXISTS, userId);
        }
        if (passportRepository.existsBySerialNumber(request.serialNumber())) {
            throw new AlreadyExistsException(ErrorCode.PASSPORT_SERIAL_EXISTS, request.serialNumber());
        }
        Passport passport = passportMapper.toEntity(request);
        user.setPassport(passport);
        return passportMapper.toResponse(passportRepository.save(passport));
    }

    public PassportResponse getPassport(Long userId) {
        return passportMapper.toResponse(findPassportOfUser(findUserWithPassport(userId)));
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void deletePassport(Long userId) {
        User user = findUserWithPassport(userId);
        findPassportOfUser(user);
        user.setPassport(null);
    }

    private User findUserWithPassport(Long id) {
        return userRepository.findByIdWithPassport(id)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND, id));
    }

    private Passport findPassportOfUser(User user) {
        if (user.getPassport() == null) {
            throw new NotFoundException(ErrorCode.PASSPORT_NOT_FOUND, user.getId());
        }
        return user.getPassport();
    }
}
