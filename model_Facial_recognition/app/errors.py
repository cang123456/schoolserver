"""业务异常：短码与 Java 侧一一对应。"""

BAD_REQUEST = 1000
NO_FACE = 1001
MULTI_FACE = 1002
LOW_QUALITY = 1003
BAD_IMAGE = 1004
LIVENESS_FAILED = 1005
NOT_READY = 1006


class FaceError(Exception):
    """带短码的业务异常，统一由 main.py 的异常处理器转成 {code,message,data}。"""

    def __init__(self, code: int, message: str):
        super().__init__(message)
        self.code = code
        self.message = message