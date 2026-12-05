package az.iktex.organization.structure.testders.exception;

import az.iktex.organization.structure.testders.enums.ErrorCode;

// 401: token yoxdur, yanlışdır, bitib və ya ləğv edilib
public class UnauthorizedException extends BaseException {

    public UnauthorizedException(ErrorCode errorCode, Object... args) {
        super(errorCode, args);
    }
}
