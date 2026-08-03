package waliapi.xiaofuge.cn.api.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import waliapi.xiaofuge.cn.types.enums.ResponseCode;

import java.io.Serializable;

/**
 * @author xiaofuge bugstack.cn @小傅哥
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Response<T> implements Serializable {

    private static final long serialVersionUID = 7000723935764546321L;

    private String code;
    private String info;
    private T data;

    public static <T> Response<T> success(T data) {
        return Response.<T>builder()
                .code(ResponseCode.SUCCESS.getCode())
                .info(ResponseCode.SUCCESS.getInfo())
                .data(data)
                .build();
    }

    public static <T> Response<T> success() {
        return success(null);
    }

    public static <T> Response<T> fail(ResponseCode code) {
        return Response.<T>builder()
                .code(code.getCode())
                .info(code.getInfo())
                .build();
    }

    public static <T> Response<T> fail(ResponseCode code, String info) {
        return Response.<T>builder()
                .code(code.getCode())
                .info(info)
                .build();
    }
}
