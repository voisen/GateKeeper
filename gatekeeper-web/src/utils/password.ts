import CryptoJS from 'crypto-js'

/**
 * 前端密码预处理：SHA-256 十六进制摘要，明文密码不会发送到服务端。
 */
export function hashClientPassword(plainPassword: string): string {
  return CryptoJS.SHA256(plainPassword).toString(CryptoJS.enc.Hex)
}
