import { defineEventHandler } from 'h3'
import { proxyToBackend } from '../utils/proxyToBackend'

/** 브라우저의 /api 요청을 백엔드로 넘긴다. */
export default defineEventHandler(event => proxyToBackend(event, useRuntimeConfig(event).backendUrl))
