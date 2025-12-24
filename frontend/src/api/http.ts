import axios from 'axios';
import { apiBaseUrl } from '../utils/env';

export const http = axios.create({
  baseURL: apiBaseUrl,
  timeout: 15000
});

http.interceptors.response.use(
  (response) => response,
  (error) => Promise.reject(error)
);
