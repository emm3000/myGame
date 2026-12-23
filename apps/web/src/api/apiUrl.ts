const { API_URL } = process.env

if (!API_URL) {
  throw new Error('API_URL is not set: the address of the api, such as http://localhost:4000')
}

export const apiUrl: string = API_URL
