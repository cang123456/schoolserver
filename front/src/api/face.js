/**
 * 人脸识别接口：状态查询、底照录入、1:1 核验
 * <p>图片先通过 uploadFile 上传到后端，再把 /files/ 相对地址提交给人脸接口，
 * 避免把 base64 塞进 JSON 请求体。</p>
 */
import { get, post, uploadFile } from './request'

/** 人脸状态（关闭时后端直接返回 enabled=false，不报错） */
export const getFaceStatus = () => get('/face/status', {}, { silent: true })

/** 录入底照：单张照片即可录入，后端自动生成特征底照 */
export const enrollFace = (data) => post('/face/enroll', data)

/** 主动核验：不通过也返回 200，便于展示分数与剩余次数；自动识别时静默调用不弹错误提示 */
export const verifyFace = (data, options = {}) => post('/face/verify', data, { silent: true, ...options })

export { uploadFile }