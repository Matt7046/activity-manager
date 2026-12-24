"use client";
import axios from 'axios';
import { i18n } from "@lingui/core";
import { TypeMessage } from '../../page/page-layout/PageLayout';
import apiConfig from '../structure/ApiConfig';
import { HttpStatus, TypeAlertColor } from '../structure/Constant';
import { buildRequestErrorAlert, getServerUnavailableMessage, translateApiMessages } from '../structure/Utils';

const alertRequestError = (
  funzioneMessage: ((message?: TypeMessage) => void) | undefined,
  error: unknown,
  showSuccess: boolean
) => {
  if (funzioneMessage) {
    eseguiAlert(funzioneMessage, buildRequestErrorAlert(error), showSuccess);
  }
};

const apiClient = () => {
  // Retire the obsolete storage key without reading the old credential.
  try { localStorage.removeItem('token'); } catch { /* storage disabled */ }
  return axios.create({
    baseURL: apiConfig.baseURL,
    timeout: 20000,
    headers: { 'X-Colors-App': '1' },
  });
};

const apiClientPublic = apiClient;
export const endSession = (all = false) => apiClient().post('auth/logout', {}, { params: { all } });

// Funzione per ottenere dati dall'API
export const getData = async (endpoint: string, data: any, setLoading?: (loading: boolean) => void,
  funzioneMessage?: (message?: TypeMessage) => void, showSuccess?: boolean
) => {
  showSuccess = showSuccess ?? false;
  setLoading = setLoading ?? (() => { });
  setLoading(true);  // Mostra lo spinner prima della richiesta
  try {
    const response = await apiClient().get(endpoint);
    response.data.status = response.data.status === undefined ? HttpStatus.OK : response.data.status;
    const message: TypeMessage = {
      titleMessage: response.data.status === HttpStatus.OK ? "Successo nella richiesta" : "Errore nella richiesta",
      typeMessage: response.data.status === HttpStatus.OK ? TypeAlertColor.SUCCESS : TypeAlertColor.ERROR,
      message: response.data.status === HttpStatus.OK ? null : response.data.errors,
    }
    eseguiAlert(funzioneMessage!, message, showSuccess, response);
    return response.data; // Restituisce i dati della risposta
  } catch (error: any) {
    alertRequestError(funzioneMessage, error, showSuccess);
    throw error;
  } finally {
    setLoading(false);  // Nascondi lo spinner dopo che la risposta è arrivata
  }
};

export const postData = async (endpoint: string, data: any, setLoading?: (loading: boolean) => void,
  funzioneMessage?: (message?: TypeMessage) => void, showSuccess?: boolean
) => {

  showSuccess = showSuccess ?? false;
  setLoading = setLoading ?? (() => { });
  setLoading(true);  // Mostra lo spinner prima della richiesta
  try {
    const response = await apiClient().post(endpoint, data);
    response.data.status = response.data.status === undefined ? HttpStatus.OK : response.data.status;
    const message: TypeMessage = {
      titleMessage: response.data.status === HttpStatus.OK ? "Successo nella richiesta" : "Errore nella richiesta",
      typeMessage: response.data.status === HttpStatus.OK ? TypeAlertColor.SUCCESS : TypeAlertColor.ERROR,
      message: response.data.status === HttpStatus.OK ? null : response.data.errors,
    }
    eseguiAlert(funzioneMessage!, message, showSuccess, response);
    return response.data; // Restituisce i dati della risposta
  } catch (error: any) {
    alertRequestError(funzioneMessage, error, showSuccess);
    throw error;
  } finally {
    setLoading(false);  // Nascondi lo spinner dopo che la risposta è arrivata
  }
};

export const postDataPublic = async (endpoint: string, data: any, setLoading?: (loading: boolean) => void,
  funzioneMessage?: (message?: TypeMessage) => void, showSuccess?: boolean
) => {


  showSuccess = showSuccess ?? false;
  setLoading = setLoading ?? (() => { });
  setLoading(true);  // Mostra lo spinner prima della richiesta
  try {
    const response = await apiClientPublic().post(endpoint, data);
    response.data.status = response.data.status === undefined ? HttpStatus.OK : response.data.status;
    const message: TypeMessage = {
      titleMessage: response.data.status === HttpStatus.OK ? "Successo nella richiesta" : "Errore nella richiesta",
      typeMessage: response.data.status === HttpStatus.OK ? TypeAlertColor.SUCCESS : TypeAlertColor.ERROR,
      message: response.data.status === HttpStatus.OK ? null : response.data.errors,
    }
    eseguiAlert(funzioneMessage!, message, showSuccess, response);
    return response.data; // Restituisce i dati della risposta
  } catch (error: any) {
    alertRequestError(funzioneMessage, error, showSuccess);
    throw error;
  } finally {
    setLoading(false);  // Nascondi lo spinner dopo che la risposta è arrivata
  }
};

/** Upload multipart: non impostare Content-Type (boundary automatico), timeout lungo per foto mobile. */
export const postDataMultipart = async (endpoint: string, data: FormData, setLoading?: (loading: boolean) => void,
  funzioneMessage?: (message?: TypeMessage) => void, showSuccess?: boolean
) => {
  showSuccess = showSuccess ?? false;
  setLoading = setLoading ?? (() => { });
  setLoading(true);
  try {
    const response = await apiClient().post(endpoint, data, { timeout: 120_000 });
    response.data.status = response.data.status === undefined ? HttpStatus.OK : response.data.status;
    const message: TypeMessage = {
      titleMessage: response.data.status === HttpStatus.OK ? "Successo nella richiesta" : "Errore nella richiesta",
      typeMessage: response.data.status === HttpStatus.OK ? TypeAlertColor.SUCCESS : TypeAlertColor.ERROR,
      message: response.data.status === HttpStatus.OK ? null : response.data.errors,
    }
    eseguiAlert(funzioneMessage!, message, showSuccess, response);
    return response.data;
  } catch (error: any) {
    alertRequestError(funzioneMessage, error, showSuccess);
    throw error;
  } finally {
    setLoading(false);
  }
};

export const postDataFormData = async (endpoint: string, data: any, setLoading?: (loading: boolean) => void,
  funzioneMessage?: (message?: TypeMessage) => void, showSuccess?: boolean
) => {
  const config = {
    headers: {
      'content-type': 'multipart/form-data'
    }
  }

  showSuccess = showSuccess ?? false;
  setLoading = setLoading ?? (() => { });
  setLoading(true);  // Mostra lo spinner prima della richiesta
  try {
    const response = await apiClient().post(endpoint, data, config);
    response.data.status = response.data.status === undefined ? HttpStatus.OK : response.data.status;
    const message: TypeMessage = {
      titleMessage: response.data.status === HttpStatus.OK ? "Successo nella richiesta" : "Errore nella richiesta",
      typeMessage: response.data.status === HttpStatus.OK ? TypeAlertColor.SUCCESS : TypeAlertColor.ERROR,
      message: response.data.status === HttpStatus.OK ? null : response.data.errors,
    }
    eseguiAlert(funzioneMessage!, message, showSuccess, response);
    return response.data; // Restituisce i dati della risposta
  } catch (error: any) {
    alertRequestError(funzioneMessage, error, showSuccess);
    throw error;
  } finally {
    setLoading(false);  // Nascondi lo spinner dopo che la risposta è arrivata
  }
};




// Altri metodi (PUT, DELETE, ecc.)
export const putData = async (endpoint: string, data: any, setLoading?: (loading: boolean) => void,
  funzioneMessage?: (message?: TypeMessage) => void, showSuccess?: boolean
) => {
  setLoading = setLoading ?? (() => { });
  setLoading(true);  // Mostra lo spinner prima della richiesta
  showSuccess = showSuccess ?? false;
  try {
    const response = await apiClient().put(endpoint, data);
    response.data.status = response.data.status === undefined ? 200 : response.data.status;
    const message: TypeMessage = {
      titleMessage: response.data.status === HttpStatus.OK ? "Successo nella richiesta" : "Errore nella richiesta",
      typeMessage: response.data.status === HttpStatus.OK ? TypeAlertColor.SUCCESS : TypeAlertColor.ERROR,
      message: response.data.status === HttpStatus.OK ? null : response.data.errors,
    }
    eseguiAlert(funzioneMessage!, message, showSuccess, response);
    return response.data; // Restituisce i dati della risposta
  } catch (error: any) {
    alertRequestError(funzioneMessage, error, showSuccess);
    throw error;
  } finally {
    setLoading(false);  // Nascondi lo spinner dopo che la risposta è arrivata
  }
};

export const deleteData = async (
  endpoint: string,
  body?: any, // Aggiunto il parametro body
  setLoading?: (loading: boolean) => void,
  funzioneMessage?: (message?: TypeMessage) => void,
  showSuccess?: boolean
) => {
  setLoading = setLoading ?? (() => { });
  setLoading(true);
  showSuccess = showSuccess ?? false;

  const message: TypeMessage = {
    titleMessage: "Successo nella richiesta",
    typeMessage: TypeAlertColor.SUCCESS
  };

  try {
    // Per le DELETE con body, Axios richiede l'oggetto { data: body }
    const response = await apiClient().delete(endpoint, { data: body });

    response.data.status = response.data.status === undefined ? 200 : response.data.status;
    eseguiAlert(funzioneMessage!, message, showSuccess, response);

    return response.data;
  } catch (error: any) {
    alertRequestError(funzioneMessage, error, showSuccess);
    throw error;
  } finally {
    setLoading(false);
  }
};


export const showMessageForm = async (setLoading?: (loading: boolean) => void,
  funzioneMessage?: (message?: TypeMessage) => void, showSuccess?: boolean
) => {
  showSuccess = showSuccess ?? false;
  setLoading = setLoading ?? (() => { });
  setLoading(true);  // Mostra lo spinner prima della richiesta
  try {
    eseguiAlert(funzioneMessage!, { titleMessage: "Errore nella richiesta", typeMessage: TypeAlertColor.ERROR, message: [getServerUnavailableMessage()] }, showSuccess);
    return 'ok'; // Restituisce i dati della risposta
  } catch (error: any) {
    throw error;
  } finally {
    setLoading(false);  // Nascondi lo spinner dopo che la risposta è arrivata
  }
};


export const eseguiAlert = (funzioneMessage: (message?: TypeMessage) => void, message: TypeMessage, showSuccess: boolean, response?: any) => {
  const messaggiAlert = message.message;
  response = response ?? { data: { status: HttpStatus.BAD_REQUEST, errors: messaggiAlert } }

  if (funzioneMessage) {
    const errs = response.data.errors;
    if (response.data.status !== HttpStatus.OK) {
      message.titleMessage = i18n._('error_request_title');
      message.typeMessage = TypeAlertColor.ERROR
      const rawList = Array.isArray(errs) ? errs : errs != null ? [String(errs)] : [];
      let translated = translateApiMessages(rawList, i18n);
      if (translated.length === 0 && Array.isArray(messaggiAlert) && messaggiAlert.length > 0) {
        translated = translateApiMessages(messaggiAlert.map(String), i18n);
      }
      message.message = translated.length > 0 ? translated : [getServerUnavailableMessage()];
    } else {
      message.titleMessage = "Successo nella richiesta"
      message.message = ['Operazione eseguita con successo']
    }
    if (message.typeMessage === TypeAlertColor.ERROR || (message.typeMessage === TypeAlertColor.SUCCESS && showSuccess === true)) {
      funzioneMessage(message);
    }
  }
}
export const PATH_IMAGE = 'image'
export const PATH_AUTH = 'auth'
export const PATH_ACTIVITY = 'activity';
export const PATH_GAMIFICATION = 'gamification';
export const PATH_USER_POINT = 'userpoint';
export const PATH_OPERATIVE = 'operative';
export const PATH_FAMILY_POINT = 'family-point';
export const PATH_FAMILY_LOG = 'family-log';
export const PATH_LOGACTIVITY = 'logactivity';
export const PATH_NOTIFICATION = 'notification';




